/*
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2026, Vertigo.io, team@vertigo.io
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
package io.vertigo.core.analytics.trace;

import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.vertigo.core.AbstractTestCaseJU5;
import io.vertigo.core.analytics.AnalyticsManager;
import io.vertigo.core.analytics.trace.data.TestAnalyticsAspectServices;
import io.vertigo.core.analytics.trace.data.TestAnalyticsConnectorPlugin;
import io.vertigo.core.impl.analytics.trace.TraceAspect;
import io.vertigo.core.lang.WrappedException;
import io.vertigo.core.node.config.BootConfig;
import io.vertigo.core.node.config.ModuleConfig;
import io.vertigo.core.node.config.NodeConfig;
import io.vertigo.core.param.Param;
import io.vertigo.core.plugins.analytics.log.LoggerAnalyticsConnectorPlugin;

public final class TraceAnalyticsTest extends AbstractTestCaseJU5 {

	private static final String PRICE = "PRICE";

	private static final String WEIGHT = "WEIGHT";

	private static final String TEST_CATEGORY = "test";

	private final Logger log = LogManager.getLogger(getClass());

	@Inject
	private AnalyticsManager analyticsManager;

	@Inject
	private TestAnalyticsAspectServices analyticsAspectServices;

	@Override
	protected NodeConfig buildNodeConfig() {
		return NodeConfig.builder()
				.withBoot(BootConfig.builder()
						.withSmartLoggerAnalyticsConnector(Param.of("aggregatedBy", "test"))
						.withSocketLoggerAnalyticsConnector()
						.addAnalyticsConnectorPlugin(TestAnalyticsConnectorPlugin.class)
						.addAnalyticsConnectorPlugin(LoggerAnalyticsConnectorPlugin.class)
						.build())
				.addModule(ModuleConfig.builder("vertigo-core-aspect")
						.addAspect(TraceAspect.class)
						.build())
				.addModule(ModuleConfig.builder("vertigo-test")
						.addComponent(TestAnalyticsAspectServices.class)
						.build())
				.build();

	}

	@Override
	protected void doTearDown() throws Exception {
		Thread.sleep(1050); //wait for one run of the daemon
	}

	/**
	 * One trace increments two measures, a weight and a price, once for each of the 1000 articles.
	 */
	@Test
	public void test1000Articles() {
		analyticsManager.trace(
				TEST_CATEGORY,
				"/create/articles",
				tracer -> {
					for (int i = 0; i < 1000; i++) {
						tracer.incMeasure(WEIGHT, 25)
								.incMeasure(PRICE, 10);
					}
				});
		try {
			Thread.sleep(1);
		} catch (final InterruptedException e) {
			throw WrappedException.wrap(e);
		}
		assertTrue(true);
	}

	/**
	 * Outside a trace, there is no current tracer, so the measure goes nowhere.
	 */
	@Test
	public void testNoProcess() {
		analyticsManager.getCurrentTracer().ifPresent(
				tracer -> tracer.incMeasure(WEIGHT, 25));
		//no current tracer: the call must not fail
		assertTrue(true);
	}

	@Test
	public void testAspect() {
		TestAnalyticsConnectorPlugin.reset();
		final int result = analyticsAspectServices.add(1, 2);
		Assertions.assertEquals(3, result);
		//---
		Assertions.assertEquals(1, TestAnalyticsConnectorPlugin.getCount());
		Assertions.assertEquals("test", TestAnalyticsConnectorPlugin.getLastcategory());
	}

	@Test
	public void testConnectors() {
		TestAnalyticsConnectorPlugin.reset();
		for (int i = 0; i < 50; i++) {
			final int result = analyticsAspectServices.add(i, 2 * i);
			Assertions.assertEquals(3 * i, result);
		}
		for (int i = 0; i < 50; i++) {
			analyticsAspectServices.checkPositive(i);
		}
		Assertions.assertEquals(100, TestAnalyticsConnectorPlugin.getCount());
		Assertions.assertEquals("test", TestAnalyticsConnectorPlugin.getLastcategory());

	}

	@Test
	public void testFail() {
		Assertions.assertThrows(IllegalStateException.class, () -> {
			TestAnalyticsConnectorPlugin.reset();
			try {
				analyticsAspectServices.checkPositive(-1);
			} catch (final IllegalStateException e) {
				Assertions.assertEquals(1, TestAnalyticsConnectorPlugin.getCount());
				Assertions.assertEquals("test", TestAnalyticsConnectorPlugin.getLastcategory());
				throw e;
			}
		});

	}

	@Test
	public void testSetMeasures() {
		TestAnalyticsConnectorPlugin.reset();
		Assertions.assertEquals(null, TestAnalyticsConnectorPlugin.getLastPrice());
		analyticsAspectServices.setMeasure();
		Assertions.assertEquals(100D, TestAnalyticsConnectorPlugin.getLastPrice().doubleValue());
	}

	@Test
	public void testSetAndIncMeasures() {
		TestAnalyticsConnectorPlugin.reset();
		analyticsAspectServices.setAndIncMeasure();
		Assertions.assertEquals(120D, TestAnalyticsConnectorPlugin.getLastPrice().doubleValue());
	}

	@Test
	public void testIncMeasures() {
		TestAnalyticsConnectorPlugin.reset();
		analyticsAspectServices.incMeasure();
		Assertions.assertEquals(10D, TestAnalyticsConnectorPlugin.getLastPrice().doubleValue());
	}

	/**
	 * Same scenario as {@link #test1000Articles()}: no step disables analytics.
	 */
	@Test
	public void testOff() {
		test1000Articles();
	}

	/**
	 * Nested traces: the trace of the orders opens 1000 traces of {@link #test1000Articles()}.
	 */
	@Test
	public void test1000Commandes() {
		final long start = System.currentTimeMillis();
		analyticsManager.trace(
				TEST_CATEGORY,
				"/create/orders",
				tracer -> {
					for (int i = 0; i < 1000; i++) {
						tracer.incMeasure(PRICE, 5);
						test1000Articles();
					}
				});
		log.trace("elapsed = " + (System.currentTimeMillis() - start));
	}

	@Test
	public void testAddTag() {
		analyticsManager.trace(
				TEST_CATEGORY,
				"/create/orders",
				tracer -> {
					tracer.setTag("testTag", "MyTag");
				});
		//a tag must not make the trace fail
		assertTrue(true);
	}

	@Test
	public void testAddMetadata() {
		analyticsManager.trace(
				TEST_CATEGORY,
				"/create/orders",
				tracer -> {
					tracer.setMetadata("testMetaData", "MyMetaData");
				});
		//metadata must not make the trace fail
		assertTrue(true);
	}
}
