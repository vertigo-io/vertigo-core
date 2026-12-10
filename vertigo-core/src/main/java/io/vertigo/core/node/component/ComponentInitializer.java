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
 * An object that the node creates and injects, then runs once when the node starts.
 * - the node does not register an initializer in the component space
 * - an initializer cannot be Activeable
 *
 * @author npiedeloup, pchretien
 */
public interface ComponentInitializer {
	/**
	 * The node calls this method once, after all the components start and before the hooks run.
	 */
	void init();
}
