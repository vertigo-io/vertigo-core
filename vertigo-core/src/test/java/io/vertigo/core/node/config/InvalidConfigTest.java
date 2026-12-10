/*
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2025, Vertigo.io, team@vertigo.io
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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.vertigo.core.node.AutoCloseableNode;
import io.vertigo.core.node.component.data.BioManager;
import io.vertigo.core.node.component.data.BioManagerImpl;
import io.vertigo.core.node.component.data.MathManager;
import io.vertigo.core.node.component.data.MathManagerImpl;
import io.vertigo.core.node.component.data.SimpleMathPlugin;
import io.vertigo.core.param.Param;

public final class InvalidConfigTest {

	// --- Missing params ---

	@Test
	public void testMissingRequiredParam() {
		// MathManagerImpl needs the param "start". The config does not give it.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class)
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "20"))
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	@Test
	public void testMissingRequiredPluginParam() {
		// SimpleMathPlugin needs the param "factor". The config does not give it.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "100"))
						.addPlugin(SimpleMathPlugin.class)
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	// --- Missing dependencies ---

	@Test
	public void testMissingDependency() {
		// BioManagerImpl needs MathManager. No module registers MathManager.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(BioManager.class, BioManagerImpl.class)
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	@Test
	public void testMissingPlugin() {
		// MathManagerImpl needs a MathPlugin. No module registers a MathPlugin.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "100"))
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	// --- Params with a wrong type ---

	@Test
	public void testWrongParamType() {
		// The param "start" must be an int. The config gives a string that is not a number.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "not_a_number"))
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "20"))
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	// --- Module with a blank name ---

	@Test
	public void testModuleWithBlankName() {
		Assertions.assertThrows(RuntimeException.class, () -> {
			ModuleConfig.builder("").build();
		});
	}

	// --- A NodeConfig without locales stays valid ---

	@Test
	public void testNodeWithoutLocales() {
		// A node without locales is valid. It has no LocaleManager.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "100"))
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "20"))
						.build())
				.build();

		try (AutoCloseableNode node = new AutoCloseableNode(nodeConfig)) {
			final MathManager mathManager = node.getComponentSpace().resolve(MathManager.class);
			Assertions.assertEquals(123, mathManager.add(1, 2));
		}
	}

	// --- Duplicate component ---

	@Test
	public void testDuplicateComponent() {
		// Two modules register a component with the same API interface.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "100"))
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "20"))
						.build())
				.addModule(ModuleConfig.builder("bio2")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "200"))
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "30"))
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	// --- Unused plugin ---

	@Test
	public void testUnusedPlugin() {
		// The module registers a plugin that no component uses. The boot must fail.
		// ComponentSpaceTest.testHome2 tests the same case.
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(BioManager.class, BioManagerImpl.class)
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "100"))
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "20"))
						.addPlugin(io.vertigo.core.node.component.data.SimpleDummyPlugin.class)
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	// --- Unused param ---

	@Test
	public void testUnusedParam() {
		// The component does not use the param "unknownParam".
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "100"),
								Param.of("unknownParam", "value"))
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "20"))
						.build())
				.build();

		Assertions.assertThrows(RuntimeException.class, () -> {
			try (AutoCloseableNode _ = new AutoCloseableNode(nodeConfig)) {
				// The boot fails before this line.
			}
		});
	}

	// --- Resolve an unknown component ---

	@Test
	public void testResolveUnknownComponent() {
		final NodeConfig nodeConfig = NodeConfig.builder()
				.addModule(ModuleConfig.builder("bio")
						.addComponent(MathManager.class, MathManagerImpl.class,
								Param.of("start", "100"))
						.addPlugin(SimpleMathPlugin.class,
								Param.of("factor", "20"))
						.build())
				.build();

		try (AutoCloseableNode node = new AutoCloseableNode(nodeConfig)) {
			Assertions.assertThrows(RuntimeException.class, () -> {
				node.getComponentSpace().resolve(BioManager.class);
			});
		}
	}
}
