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
 * The node class is the core of vertigo.
 * @author pchretien
 */
public final class AutoCloseableNode implements Node, AutoCloseable {
	private enum State {
		/** Components are starting*/
		STARTING,
		/** Components are started*/
		ACTIVE,
		/** Components are stopping*/
		STOPPING,
		/** App is closed, good bye !*/
		CLOSED
	}

	private static final Logger LOGGER = LogManager.getLogger(AutoCloseableNode.class);

	private static final AtomicReference<Node> CURRENT_APP_REF = new AtomicReference<>();

	//Start : used to have 'uptime'
	private final Instant start;
	private final NodeConfig nodeConfig;
	private State state;

	private final DefinitionSpaceWritable definitionSpaceWritable = new DefinitionSpaceWritable();
	private final ComponentSpaceWritable componentSpaceWritable = new ComponentSpaceWritable();

	//to be replaced by event ??
	private final List<Runnable> preActivateFunctions = new ArrayList<>();

	/**
	 * Constructor.
	 * @param nodeConfig Application configuration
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
			//-- 0. Start logger
			nodeConfig.bootConfig().logConfigOpt().ifPresent(AutoCloseableNode::initLog);
			//-- 1. Loads all components
			loadComponents();
			printComponents();
			//-- 2. Loads all definitions
			loadDefinitions();

			//--3. init (Init all Initializers and starts activeable components)
			//-----3.a Starts activeable components
			componentSpaceWritable.start();
			//-----3.b Init all Initializers
			/*
			 * componentInitializers are created and the init() is called on each.
			 * Notice :
			 * these components are not registered in the componentSpace.
			 * that's why this kind of component can't be activeable.
			 */
			initializeAllComponents();

			//--4. App is active with a special hook
			//-----4.a Hook  : post just in case
			appPreActivate();
			//-----4.b
			state = State.ACTIVE;
		} catch (final Exception e) {
			close();
			throw new IllegalStateException("an error occurred when starting", e);
		}
	}

	private void loadComponents() {
		//During boot there are no initializers, aspects, or definitions
		//Creates and register all components (and aspects and Proxies).
		//all components can be parameterized
		ComponentSpaceLoader.startLoading(componentSpaceWritable, nodeConfig.bootConfig().aspectPlugin())
				//-- 1.a - BootStrap : create native components : ResourceManager, ParamManager, LocaleManager
				.loadBootComponents(nodeConfig.bootConfig().coreComponentConfigs())
				//-- 1.b - other components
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
		//-----a Loads all definitions provided by DefinitionProvider
		//-----b Loads all definitions provided by components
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

	/** {@inheritDoc} */
	@Override
	public void close() {
		//On error, try to cleanly close the started components.
		Assertion.check()
				.isTrue(state == State.ACTIVE || state == State.STARTING, "App with a state '{0}' can not be be closed", state);
		state = State.STOPPING;
		//-----
		try {
			appStop();
		} catch (final Exception e) {
			LOGGER.error("an error occurred when stopping", e);
			//Regardless of the state, we fail on stop.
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
		//We publish the Read Only version
		return definitionSpaceWritable;
	}

	@Override
	public ComponentSpace getComponentSpace() {
		//We publish the Read Only version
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
			// With configureAndWatch (uses an anonymous thread)
			// the log4j config file can be modified at runtime
			// but in case of hot-deploy, the thread remains which can cause issues.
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

	/**
	 * @return Application
	 */
	static Node getCurrentApp() {
		final Node node = CURRENT_APP_REF.get();
		Assertion.check()
				.isNotNull(node, "node has not been started");
		//no synchronized for perf purpose
		return node;
	}

}
