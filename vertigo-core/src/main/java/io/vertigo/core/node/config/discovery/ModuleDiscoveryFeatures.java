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
package io.vertigo.core.node.config.discovery;

import io.vertigo.core.impl.locale.LocaleDefinitionProvider;
import io.vertigo.core.node.config.Features;
import io.vertigo.core.param.Param;

/**
 * A module that finds its components in a package tree, by default the package of the subclass.
 * - a {@link LocaleDefinitionProvider} reads the message keys of the package getPackageRoot() + getI18nPackage()
 * - a second {@link LocaleDefinitionProvider} reads the message keys of the package getPackageRoot() + ".domain"
 *
 * @author mlaroche
 */
public abstract class ModuleDiscoveryFeatures<F> extends Features<F> {

	protected ModuleDiscoveryFeatures(final String name) {
		super(name);
	}

	protected String getPackageRoot() {
		return this.getClass().getPackage().getName();
	}

	/**
	 * @return the suffix of the i18n package after the package root, with a leading dot
	 */
	protected String getI18nPackage() {
		return ".i18n";
	}

	@Override
	protected void buildFeatures() {
		//components, for example DAO, PAO, services and web services
		ComponentDiscovery.registerComponents(getPackageRoot(), getModuleConfigBuilder());
		// i18n
		getModuleConfigBuilder()
				.addDefinitionProvider(LocaleDefinitionProvider.class,
						Param.of("package", getPackageRoot() + getI18nPackage()))
				.addDefinitionProvider(LocaleDefinitionProvider.class,
						Param.of("package", getPackageRoot() + ".domain")); // the message keys of the generated model
	}

}
