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
 * The common type of all the components of a node: {@link Component}, {@link Plugin}, {@link Connector} and {@link Amplifier}.
 * - a component gives technical or business services, and it must be thread-safe
 * - a component can be Activeable, can have aspects and can receive params
 * - each component belongs to one module
 * - a Component has an impl, and its API is optional
 * - an Amplifier has an API and no impl: the node creates a proxy
 * - a Plugin has an API and an impl, and a component of its module must inject it
 * - a Connector has an impl, and its API is optional
 * - a plugin hides a specific library, so a new version of this library changes only the plugin
 * - a marker type, such as {@link Manager}, groups the components of one kind
 *
 * @author pchretien
 */
public sealed interface CoreComponent permits Component, Plugin, Connector, Amplifier {
}
