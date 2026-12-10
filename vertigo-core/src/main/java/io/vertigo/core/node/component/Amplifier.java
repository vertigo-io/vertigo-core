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
 * A component made only of an interface: the node creates a proxy, and amplifier methods run its methods.
 * - an annotation on each method, or on the interface, selects the amplifier method that runs it
 * - the typical use is a simple client for a remote server, for example sql, web services or redis
 *
 * @author pchretien
 */
public non-sealed interface Amplifier extends CoreComponent {
	//
}
