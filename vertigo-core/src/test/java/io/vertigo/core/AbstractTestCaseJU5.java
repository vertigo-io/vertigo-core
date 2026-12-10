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
package io.vertigo.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import io.vertigo.core.node.AutoCloseableNode;
import io.vertigo.core.node.Node;
import io.vertigo.core.node.component.di.DIInjector;
import io.vertigo.core.node.config.NodeConfig;

/**
 * Base class for a test that needs a node: a new node starts before each test and closes after it.
 * The injected fields of the test get their components from this node.
 */
public abstract class AbstractTestCaseJU5 {
	private AutoCloseableNode node;

	protected final Node getApp() {
		return node;
	}

	/**
	 * Does nothing: a test calls it to use a value that it does not check.
	 */
	protected static void nop(final Object o) {
		// nothing
	}

	@BeforeEach
	public final void setUp() throws Exception {
		openApp();
		doSetUp();
	}

	/**
	 * Runs before each test, after the node starts.
	 */
	protected void doSetUp() throws Exception {
		// nothing by default
	}

	@AfterEach
	public final void tearDown() throws Exception {
		try {
			doTearDown();
		} finally {
			closeApp();
		}
		doAfterTearDown();
	}

	private void openApp() {
		node = new AutoCloseableNode(buildNodeConfig());
		DIInjector.injectMembers(this, node.getComponentSpace());
	}

	private void closeApp() {
		if (node != null) {
			node.close();
		}
	}

	/**
	 * Runs after each test, before the node closes.
	 */
	protected void doTearDown() throws Exception {
		// nothing by default
	}

	/**
	 * Runs after each test, after the node closes.
	 */
	protected void doAfterTearDown() {
		// nothing by default
	}

	/**
	 * Runs before each test: each test gets a new node, built from this config.
	 */
	protected abstract NodeConfig buildNodeConfig();

}
