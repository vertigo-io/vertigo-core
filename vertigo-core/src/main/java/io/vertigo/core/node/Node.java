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
package io.vertigo.core.node;

import java.time.Instant;

import io.vertigo.core.node.component.ComponentSpace;
import io.vertigo.core.node.config.NodeConfig;
import io.vertigo.core.node.definition.DefinitionSpace;

/**
 * The running instance of vertigo: it gives access to the definition space and to the component space.
 *
 * @author pchretien
 */
public interface Node {

	/**
	 * The current node is available from the start of the boot until the node closes.
	 * The call fails when no node exists.
	 */
	static Node getNode() {
		return AutoCloseableNode.getCurrentApp();
	}

	/**
	 * Registers a hook that the node runs once, at the end of the boot: after the components start and the initializers run.
	 * A call after the boot fails.
	 */
	void registerPreActivateFunction(final Runnable postStartFunction);

	/**
	 * @return the instant when the boot started
	 */
	Instant getStart();

	NodeConfig getNodeConfig();

	DefinitionSpace getDefinitionSpace();

	ComponentSpace getComponentSpace();

}
