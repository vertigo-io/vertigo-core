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

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.ComponentInitializer;

/**
 * - the node creates the initializer and calls its init method after it starts all the components
 * - the node does not register the initializer in the component space
 * - the node refuses an initializer that is Activeable
 *
 * @author pchretien
 */
public record ComponentInitializerConfig(Class<? extends ComponentInitializer> componentInitializerClass) {

	public ComponentInitializerConfig {
		Assertion.check().isNotNull(componentInitializerClass);
	}
}
