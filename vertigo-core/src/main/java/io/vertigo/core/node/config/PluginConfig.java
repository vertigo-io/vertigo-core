/**
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2023, Vertigo.io, team@vertigo.io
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
package io.vertigo.core.node.config;

import java.util.List;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.Plugin;
import io.vertigo.core.param.Param;

/**
 * - many plugins can share the same api, for example one plugin for each file format
 * - the same impl can appear many times with other params, for example one plugin for each channel
 * - a component of the same module must inject the plugin, else the node does not start
 *
 * @author npiedeloup, pchretien
 *
 * @param apiClass an interface that extends Plugin: it gives the id of the plugin
 */
public record PluginConfig(
		Class<? extends Plugin> apiClass,
		Class<? extends Plugin> implClass,
		List<Param> params) {

	public PluginConfig {
		Assertion.check()
				.isNotNull(apiClass)
				.isNotNull(implClass)
				.isTrue(Plugin.class.isAssignableFrom(apiClass), "api class {0} must implement {1}", apiClass, Plugin.class)
				.isTrue(apiClass.isAssignableFrom(implClass), "impl class {0} must implement {1}", implClass, apiClass)
				.isTrue(apiClass.isInterface(), "api class {0} must be an interface", apiClass)
				.isNotNull(params);
		//---
		params = List.copyOf(params);
	}
}
