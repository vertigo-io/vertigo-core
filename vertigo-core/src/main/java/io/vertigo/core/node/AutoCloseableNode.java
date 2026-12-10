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

import java.io.File;
import java.net.URL;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.config.Configurator;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.WrappedException;
import io.vertigo.core.node.component.Activeable;
import io.vertigo.core.node.component.ComponentInitializer;
import io.vertigo.core.node.component.ComponentSpace;
import io.vertigo.core.node.component.di.DIInjector;
import io.vertigo.core.node.component.loader.ComponentSpaceLoader;
import io.vertigo.core.node.component.loader.ComponentSpaceWritable;
import io.vertigo.core.node.config.ComponentInitializerConfig;
import io.vertigo.core.node.config.LogConfig;
import io.vertigo.core.node.config.NodeConfig;
import io.vertigo.core.node.definition.DefinitionSpace;
import io.vertigo.core.node.definition.loader.DefinitionSpaceLoader;
import io.vertigo.core.node.definition.loader.DefinitionSpaceWritable;

/**
 * Default {@link Node}: the constructor runs the boot, and {@link #close()} stops the node.
 * - the state goes from STARTING to ACTIVE, then to STOPPING and CLOSED
 * - only one node exists at a time in the JVM
 *
 * @author pchretien
 */
public final class AutoCloseableNode implements Node, AutoCloseable {
	private enum State {
		STARTING,
		ACTIVE,
		STOPPING,
		CLOSED
	}

	private static final Logger LOGGER = LogManager.getLogger(AutoCloseableNode.class);

	private static final AtomicReference<Node> CURRENT_APP_REF = new AtomicReference<>();

	// Used to compute the uptime.
	private final Instant start;
	private final NodeConfig nodeConfig;
	private State state;

	private final DefinitionSpaceWritable definitionSpaceWritable = new DefinitionSpaceWritable();
	private final ComponentSpaceWritable componentSpaceWritable = new ComponentSpaceWritable();

	// An event may replace these hooks later.
	private final List<Runnable> preActivateFunctions = new ArrayList<>();

	/**
	 * Runs the boot of the node.
	 * - the boot loads the components, then loads the definitions
	 * - then the boot starts the components, runs the initializers and runs the hooks
	 * - when the boot fails, the node stops the started components and closes
	 * - then the constructor throws an IllegalStateException
	 */
	public AutoCloseableNode(final NodeConfig nodeConfig) {
		Assertion.check()
				.isNotNull(nodeConfig);
		//-----
		start = Instant.now();
		this.nodeConfig = nodeConfig;
		setCurrentApp(this);
		state = State.STARTING;
		//--
		try {
			//-- 0. Configure the logger
			nodeConfig.bootConfig().logConfigOpt().ifPresent(AutoCloseableNode::initLog);
			//-- 1. Load the components
			loadComponents();
			printComponents();
			//-- 2. Load the definitions
			loadDefinitions();

			//--3. Start the components, then run the initializers
			//-----3.a Start the Activeable components
			componentSpaceWritable.start();
			//-----3.b Run the initializers
			/*
			 * The node creates each initializer, then calls its init().
			 * The node does not register the initializers in the component space.
			 * For this reason, an initializer cannot be Activeable.
			 */
			initializeAllComponents();

			//--4. Run the hooks, then the node is active
			//-----4.a Run the hooks
			appPreActivate();
			//-----4.b
			state = State.ACTIVE;
		} catch (final Exception e) {
			close();
			throw new IllegalStateException("an error occurred when starting", e);
		}
	}

	private void loadComponents() {
		// At this step, no initializer and no definition exists.
		// The loader creates and registers the components, the aspects and the amplifier methods.
		// Each component can receive params.
		ComponentSpaceLoader.startLoading(componentSpaceWritable, nodeConfig.bootConfig().aspectPlugin())
				//-- 1.a - Create the boot components, for example ResourceManager and ParamManager
				.loadBootComponents(nodeConfig.bootConfig().coreComponentConfigs())
				//-- 1.b - Create the components of the modules
				.loadAllComponentsAndAspects(nodeConfig.moduleConfigs())
				.endLoading();
	}

	private void printComponents() {
		Logo.printCredits(System.out);
		if (nodeConfig.bootConfig().isVerbose()) {
			nodeConfig.print(System.out);
		}
	}

	private void loadDefinitions() {
		//-----a Load the definitions of the definition providers of the modules
		//-----b Load the definitions of the components that are definition providers
		DefinitionSpaceLoader.startLoading(definitionSpaceWritable, componentSpaceWritable)
				.loadDefinitions(nodeConfig.moduleConfigs())
				.loadDefinitionsFromComponents()
				.endLoading();
	}

	@Override
	public void registerPreActivateFunction(final Runnable preActivateFunction) {
		Assertion.check()
				.isTrue(state == State.STARTING, "Applisteners can't be registered at runtime")
				.isNotNull(preActivateFunction);
		//-----
		preActivateFunctions.add(preActivateFunction);
	}

	private void appPreActivate() {
		preActivateFunctions
				.forEach(Runnable::run);
	}

	private void appStop() {
		componentSpaceWritable.stop();
		definitionSpaceWritable.clear();
	}

	@Override
	public void close() {
		// The constructor also calls this method when the boot fails, to stop the started components.
		Assertion.check()
				.isTrue(state == State.ACTIVE || state == State.STARTING, "App with a state '{0}' can not be be closed", state);
		state = State.STOPPING;
		//-----
		try {
			appStop();
		} catch (final Exception e) {
			LOGGER.error("an error occurred when stopping", e);
			// Throw the error to the caller: the finally block still marks the node as closed.
			throw WrappedException.wrap(e, "an error occurred when stopping");
		} finally {
			state = State.CLOSED;
			resetCurrentApp();
		}
	}

	@Override
	public Instant getStart() {
		return start;
	}

	@Override
	public NodeConfig getNodeConfig() {
		return nodeConfig;
	}

	@Override
	public DefinitionSpace getDefinitionSpace() {
		// The caller gets only the read-only interface.
		return definitionSpaceWritable;
	}

	@Override
	public ComponentSpace getComponentSpace() {
		// The caller gets only the read-only interface.
		return componentSpaceWritable;
	}

	private void initializeAllComponents() {
		for (final ComponentInitializerConfig componentInitializerConfig : nodeConfig.componentInitializerConfigs()) {
			Assertion.check()
					.isFalse(Activeable.class.isAssignableFrom(componentInitializerConfig.componentInitializerClass()),
							"The initializer '{0}' can't be activeable", componentInitializerConfig.componentInitializerClass());
			final ComponentInitializer componentInitializer = DIInjector.newInstance(componentInitializerConfig.componentInitializerClass(), componentSpaceWritable);
			componentInitializer.init();
		}
	}

	private static void initLog(final LogConfig log4Config) {
		Assertion.check()
				.isNotNull(log4Config);
		//-----
		final String log4jFileName = log4Config.fileName();
		Assertion.check()
				.isTrue(log4jFileName.endsWith(".xml"), "Use the XML format for log4j configurations (instead of : {0}).", log4jFileName);
		final URL url = Node.class.getResource(log4jFileName);
		if (url != null) {
			Configurator.initialize("definedLog4jContext", Thread.currentThread().getContextClassLoader(), log4jFileName);
			LogManager.getRootLogger().info("Log4J configuration loaded (resource): {}", url.getFile());
		} else {
			Assertion.check()
					.isTrue(new File(log4jFileName).exists(), "Log4j configuration file: {0} not found", log4jFileName);
			// configureAndWatch is not used: it starts an anonymous thread that reloads the log4j file at runtime.
			// After a hot-deploy, this thread stays alive and causes problems.
			Configurator.initialize("definedLog4jContext", null, log4jFileName);
			LogManager.getRootLogger().info("Log4J configuration loaded (file): {}", log4jFileName);
		}
	}

	private static void setCurrentApp(final Node node) {
		Assertion.check()
				.isNotNull(node);
		//--
		final boolean success = CURRENT_APP_REF.compareAndSet(null, node);
		//--
		Assertion.check()
				.isTrue(success, "current App is already set");
	}

	private static void resetCurrentApp() {
		CURRENT_APP_REF.set(null);
	}

	static Node getCurrentApp() {
		final Node node = CURRENT_APP_REF.get();
		Assertion.check()
				.isNotNull(node, "node has not been started");
		// No synchronized block, for performance: the AtomicReference is enough.
		return node;
	}

}
