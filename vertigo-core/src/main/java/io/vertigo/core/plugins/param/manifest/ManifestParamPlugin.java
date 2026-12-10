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
package io.vertigo.core.plugins.param.manifest;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Optional;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.regex.Pattern;

import jakarta.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import io.vertigo.core.impl.param.ParamPlugin;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.VSystemException;
import io.vertigo.core.param.Param;
import io.vertigo.core.param.ParamValue;
import io.vertigo.core.resource.ResourceManager;
import io.vertigo.core.util.FileUtil;

/**
 * {@link ParamPlugin} that reads the main attributes of a manifest.
 * - without a manifest, the plugin gives no param
 * - a param name with characters other than letters, digits, '-' and '_' gives no value
 *
 * @author pforhan; skerdudou
 */
public final class ManifestParamPlugin implements ParamPlugin {

	private static final Logger LOG = LogManager.getLogger(ManifestParamPlugin.class);
	private static final Pattern PARAM_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9\\-_]+$");

	private Optional<Manifest> manifestOpt;

	/**
	 * @param manifestLocationOpt the location of the manifest for the {@link ResourceManager}, META-INF/MANIFEST.MF when empty.
	 * It can contain ${user.home}, ${user.dir} or ${java.io.tmpdir}.
	 * @throws IOException when the manifest exists but the plugin cannot read it
	 */
	@Inject
	public ManifestParamPlugin(final ResourceManager resourceManager,
			@ParamValue("url") final Optional<String> manifestLocationOpt) throws IOException {
		Assertion.check()
				.isNotNull(resourceManager);
		//-----
		try {
			final URL configURL = resourceManager.resolve(FileUtil.translatePath(manifestLocationOpt.orElse("META-INF/MANIFEST.MF")));
			manifestOpt = Optional.of(loadManifest(configURL));
		} catch (final VSystemException e) {
			LOG.trace("No MANIFEST.MF present", e);
			manifestOpt = Optional.empty();
		}
	}

	private static Manifest loadManifest(final URL configURL) throws IOException {
		try (final InputStream input = configURL.openStream()) {
			return new Manifest(input);
		}
	}

	@Override
	public Optional<Param> getParam(final String paramName) {
		Assertion.check().isNotBlank(paramName);
		//-----
		if (manifestOpt.isEmpty() || !isValidParamName(paramName)) {
			return Optional.empty();
		}
		final Attributes attr = manifestOpt.get().getMainAttributes();
		if (attr == null) {
			return Optional.empty();
		}
		final String value = attr.getValue(paramName);

		return value != null ? Optional.of(Param.of(paramName, value)) : Optional.empty();
	}

	private static boolean isValidParamName(final String paramName) {
		return PARAM_NAME_PATTERN.matcher(paramName).find();
	}
}
