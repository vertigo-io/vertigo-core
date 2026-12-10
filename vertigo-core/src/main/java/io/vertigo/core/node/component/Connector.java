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
package io.vertigo.core.node.component;

/**
 * A component that gives the client of a library or a product, with no business purpose.
 * - a plugin uses a connector to implement its functions with this library
 * - a connector must be thread-safe, because all its users share one instance
 * - a connector can be Activeable
 *
 * @author mlaroche
 */
public non-sealed interface Connector<C> extends CoreComponent {

	String DEFAULT_CONNECTOR_NAME = "main";

	/**
	 * A plugin uses this name to find one connector among several instances of the same connector, for example the "secondary" database.
	 * The default is {@link #DEFAULT_CONNECTOR_NAME}.
	 * A connector can take another name from a param, for example with {@link io.vertigo.core.param.ParamValue}.
	 */
	default String getName() {
		return DEFAULT_CONNECTOR_NAME;
	}

	C getClient();
}
