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
 * A component that the node starts during the boot and stops when the node closes.
 *
 * @author pchretien
 */
public interface Activeable {
	/**
	 * The node calls this method once, after it creates and injects all the components and loads all the definitions.
	 * If this method fails, the boot fails.
	 */
	void start();

	/**
	 * The node calls this method when it closes, in the reverse order of start.
	 * The node also calls it after a failed start, so it must work on a component that did not fully start.
	 * The node logs an exception from this method, then stops the other components.
	 */
	void stop();
}
