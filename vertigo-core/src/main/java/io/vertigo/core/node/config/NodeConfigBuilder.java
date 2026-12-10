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

import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;
import io.vertigo.core.lang.ListBuilder;
import io.vertigo.core.node.component.ComponentInitializer;

/**
 * - each with method accepts one call only
 * - the default appName is "myApp"
 * - the default nodeId is a random UUID
 * - the default boot config is the result of BootConfig.builder().build()
 * - by default, no flag is active
 *
 * @author npiedeloup, pchretien
 */
public final class NodeConfigBuilder implements Builder<NodeConfig> {

	private String myAppName;
	private String myNodeId;
	private String myEndPoint;
	//---
	private Set<String> myActiveFlags;
	private final ListBuilder<ModuleConfig> myModuleConfigsBuilder = new ListBuilder<>();
	private BootConfig myBootConfig;
	private final ListBuilder<ComponentInitializerConfig> myComponentInitializerConfigsBuilder = new ListBuilder<>();

	NodeConfigBuilder() {
	}

	public NodeConfigBuilder withBoot(final BootConfig bootConfig) {
		Assertion.check()
				.isNull(myBootConfig, "boot is already set")
				.isNotNull(bootConfig);
		//---
		myBootConfig = bootConfig;
		return this;
	}

	public NodeConfigBuilder withActiveFlags(final Set<String> activeFlags) {
		Assertion.check()
				.isNull(myActiveFlags, "activeFlags is already set")
				.isNotNull(activeFlags);
		//---
		myActiveFlags = activeFlags;
		return this;
	}

	public NodeConfigBuilder withAppName(final String appName) {
		Assertion.check()
				.isNull(myAppName, "appName '{0}' is not allowed. appName is already defined as '{1}'", appName, myAppName)
				.isNotBlank(appName);
		// ---
		myAppName = appName;
		return this;

	}

	public NodeConfigBuilder withNodeId(final String nodeId) {
		Assertion.check()
				.isNull(myNodeId, "nodeId '{0}' is not allowed. nodeId is already defined as '{1}'", nodeId, myNodeId)
				.isNotBlank(nodeId);
		// ---
		myNodeId = nodeId;
		return this;

	}

	/**
	 * @param endPoint the address to reach this node, for example "http://localhost/"
	 */
	public NodeConfigBuilder withEndPoint(final String endPoint) {
		Assertion.check()
				.isNull(myEndPoint, "endPoint '{0}' is not allowed. endPoint is already defined as '{1}'", endPoint, myEndPoint)
				.isNotBlank(endPoint);
		// ---
		myEndPoint = endPoint;
		return this;

	}

	public NodeConfigBuilder addInitializer(final Class<? extends ComponentInitializer> componentInitializerClass) {
		Assertion.check().isNotNull(componentInitializerClass);
		//---
		myComponentInitializerConfigsBuilder.add(new ComponentInitializerConfig(componentInitializerClass));
		return this;
	}

	/**
	 * The node loads the modules in the order of the calls.
	 */
	public NodeConfigBuilder addModule(final ModuleConfig moduleConfig) {
		Assertion.check().isNotNull(moduleConfig);
		//-----
		myModuleConfigsBuilder.add(moduleConfig);
		return this;
	}

	@Override
	public NodeConfig build() {
		if (myAppName == null) {
			myAppName = "myApp";
		}
		if (myNodeId == null) {
			myNodeId = UUID.randomUUID().toString();
		}
		if (myBootConfig == null) {
			myBootConfig = BootConfig.builder().build();
		}
		if (myActiveFlags == null) {
			myActiveFlags = Collections.emptySet();
		}
		//---
		return new NodeConfig(
				myAppName,
				myNodeId,
				Optional.ofNullable(myEndPoint),
				Collections.unmodifiableSet(myActiveFlags),
				myBootConfig,
				myModuleConfigsBuilder.unmodifiable().build(),
				myComponentInitializerConfigsBuilder.unmodifiable().build());
	}

}
