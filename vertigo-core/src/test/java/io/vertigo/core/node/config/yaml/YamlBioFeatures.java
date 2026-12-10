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
package io.vertigo.core.node.config.yaml;

import io.vertigo.core.node.component.data.BioManager;
import io.vertigo.core.node.component.data.BioManagerImpl;
import io.vertigo.core.node.component.data.MathManager;
import io.vertigo.core.node.component.data.MathManagerImpl;
import io.vertigo.core.node.config.Feature;
import io.vertigo.core.node.config.Features;
import io.vertigo.core.param.Param;

/**
 * The features that the yaml files of {@link YamlAppConfigTest} use.
 */
public class YamlBioFeatures extends Features {

	public YamlBioFeatures() {
		super("yaml-bio");
	}

	@Feature("bio")
	public YamlBioFeatures withBio() {
		getModuleConfigBuilder()
				.addComponent(BioManager.class, BioManagerImpl.class);
		return this;
	}

	@Feature("math")
	public YamlBioFeatures withMath(final Param... params) {
		getModuleConfigBuilder()
				.addComponent(MathManager.class, MathManagerImpl.class, params);
		return this;
	}

	@Feature("math.mock")
	public YamlBioFeatures withMathMock() {
		return this;
	}

	@Override
	protected void buildFeatures() {
		//nothing by default
	}

}
