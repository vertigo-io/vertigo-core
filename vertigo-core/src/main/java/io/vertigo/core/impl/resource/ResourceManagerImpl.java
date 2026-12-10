/*
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2026, Vertigo.io, team@vertigo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.vertigo.core.impl.resource;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import jakarta.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import io.vertigo.core.daemon.DaemonScheduled;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.TempFile;
import io.vertigo.core.lang.VSystemException;
import io.vertigo.core.lang.WrappedException;
import io.vertigo.core.resource.ResourceManager;

/**
 * Default {@link ResourceManager}.
 * - the manager asks its plugins in order and keeps the first URL
 * - the manager throws a VSystemException when no plugin resolves the resource
 * - a daemon deletes the old temp files every five minutes
 *
 * @author pchretien
 */
public final class ResourceManagerImpl implements ResourceManager {

	private static final Logger LOG = LogManager.getLogger(ResourceManagerImpl.class);

	private final List<ResourceResolverPlugin> resourceResolverPlugins;

	/**
	 * The Vertigo temp dir must exist, and the node must be able to read it and write to it.
	 */
	@Inject
	public ResourceManagerImpl(final List<ResourceResolverPlugin> resourceResolverPlugins) {
		Assertion.check().isNotNull(resourceResolverPlugins);
		//-----
		this.resourceResolverPlugins = resourceResolverPlugins;
		//-----
		final File documentRootFile = TempFile.VERTIGO_TMP_DIR_PATH.toFile();
		Assertion.check()
				.isTrue(documentRootFile.exists(), "Vertigo temp dir doesn't exists ({0})", TempFile.VERTIGO_TMP_DIR_PATH)
				.isTrue(documentRootFile.canRead(), "Vertigo temp dir can't be read ({0})", TempFile.VERTIGO_TMP_DIR_PATH)
				.isTrue(documentRootFile.canWrite(), "Vertigo temp dir can't be write ({0})", TempFile.VERTIGO_TMP_DIR_PATH);

	}

	@Override
	public URL resolve(final String resource) {
		Assertion.check().isNotBlank(resource);
		//---
		return resourceResolverPlugins.stream()
				.map(resourceResolverPlugin -> resourceResolverPlugin.resolve(resource))
				.filter(Objects::nonNull)
				/* keep the first URL */
				.findFirst()
				/* no plugin resolves the resource: throw an exception */
				.orElseThrow(() -> new VSystemException("Resource '{0}' not found", resource));
	}

	// purge of the temp files

	/**
	 * Deletes the files of the Vertigo temp dir that are older than one hour.
	 * - the daemon also scans the subdirectories, but keeps the directories
	 * - the JVM deletes a file at exit when the daemon cannot delete it
	 * - an I/O error fails the run, after the daemon checks all the files
	 */
	@DaemonScheduled(name = "DmnPurgeTempFile", periodInSeconds = 5 * 60)
	public void deleteOldFiles() {
		final Path documentRootFile = TempFile.VERTIGO_TMP_DIR_PATH;
		final long maxTime = System.currentTimeMillis() - 60 * 60L * 1000L;
		if (Files.exists(documentRootFile)) {
			doDeleteOldFiles(documentRootFile, maxTime);
		}
	}

	private static void doDeleteOldFiles(final Path documentRootFile, final long maxTime) {
		final List<RuntimeException> processIOExceptions = new ArrayList<>();
		try (Stream<Path> fileStream = Files.list(documentRootFile)) {
			fileStream.forEach(subFile -> {
				if (Files.isDirectory(subFile) && Files.isReadable(subFile)) { //isReadable avoids a permission error
					doDeleteOldFiles(subFile, maxTime);
				} else {
					boolean shouldDelete = false;
					try {
						shouldDelete = Files.getLastModifiedTime(subFile).toMillis() <= maxTime;
						if (shouldDelete) {
							Files.delete(subFile);
						}
					} catch (final IOException e) {
						managedIOException(processIOExceptions, e);
						if (shouldDelete) {
							subFile.toFile().deleteOnExit();
						}
					}
				}
			});
		} catch (final IOException e) {
			managedIOException(processIOExceptions, e);
		}
		if (!processIOExceptions.isEmpty()) {
			throw processIOExceptions.get(0); //throw the first error, so that the daemon stat shows a failure. The log keeps all the errors.
		}
	}

	private static void managedIOException(final List<RuntimeException> processIOExceptions, final IOException causeException) {
		processIOExceptions.add(WrappedException.wrap(causeException));
		LOG.error("doDeleteOldFiles error", causeException);
	}
}
