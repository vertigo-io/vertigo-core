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
package io.vertigo.core.lang;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Creates temporary files in ${java.io.tmpdir}/vertigo/tempFiles.
 * - the JVM deletes each file when it stops normally
 * - a file can go in a subdirectory, which is created when needed
 *
 * @author npiedeloup
 */
public final class TempFile {
	/**
	 * The absolute path of ${java.io.tmpdir}/vertigo/tempFiles.
	 * The directory is created when the class loads.
	 */
	public static final Path VERTIGO_TMP_DIR_PATH;
	static {
		try {
			final Path vertigoTmpDir = Paths.get(System.getProperty("java.io.tmpdir"), "/vertigo/tempFiles");
			Files.createDirectories(vertigoTmpDir);
			VERTIGO_TMP_DIR_PATH = vertigoTmpDir.toAbsolutePath();
		} catch (final IOException e) {
			throw WrappedException.wrap(e);
		}
	}

	/**
	 * Creates an empty file in a subdirectory of {@link #VERTIGO_TMP_DIR_PATH}.
	 *
	 * @param suffix the extension with its dot, for example .tmp
	 * @param subDirectory a path relative to {@link #VERTIGO_TMP_DIR_PATH}, created when needed
	 * @throws IOException when the file or the subdirectory cannot be created
	 */
	public static File of(final String prefix, final String suffix, final String subDirectory) throws IOException {
		Assertion.check()
				.isNotBlank(prefix)
				.isNotNull(suffix)
				.isNotBlank(subDirectory);
		//---
		return of(prefix, suffix, Files.createDirectories(VERTIGO_TMP_DIR_PATH.resolve(subDirectory)));
	}

	/**
	 * Creates an empty file in {@link #VERTIGO_TMP_DIR_PATH}.
	 *
	 * @param suffix the extension with its dot, for example .tmp
	 * @throws IOException when the file cannot be created
	 */
	public static File of(final String prefix, final String suffix) throws IOException {
		Assertion.check()
				.isNotBlank(prefix)
				.isNotNull(suffix);
		//---
		return of(prefix, suffix, Files.createDirectories(VERTIGO_TMP_DIR_PATH));
	}

	private static File of(final String prefix, final String suffix, final Path path) throws IOException {
		final File file = Files.createTempFile(path, prefix, suffix).toFile();
		file.deleteOnExit();
		return file;
	}

	// No finalize method: the garbage collector can free a TempFile while a VFile still uses its path.
	// The daemon of the fileManager removes the old files.
}
