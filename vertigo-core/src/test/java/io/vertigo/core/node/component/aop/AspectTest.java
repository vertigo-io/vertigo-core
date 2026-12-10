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
package io.vertigo.core.node.component.aop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.vertigo.core.AbstractTestCaseJU5;
import io.vertigo.core.node.component.AspectPlugin;
import io.vertigo.core.node.component.aop.data.MyException;
import io.vertigo.core.node.component.aop.data.aspects.OneMoreAspect;
import io.vertigo.core.node.component.aop.data.aspects.TenMoreAspect;
import io.vertigo.core.node.component.aop.data.components.A;
import io.vertigo.core.node.component.aop.data.components.B;
import io.vertigo.core.node.component.aop.data.components.BImpl;
import io.vertigo.core.node.component.aop.data.components.C;
import io.vertigo.core.node.component.aop.data.components.Computer;
import io.vertigo.core.node.component.aop.data.components.ComputerImpl;
import io.vertigo.core.node.component.aop.data.components.F;
import io.vertigo.core.node.component.aop.data.components.G;
import io.vertigo.core.node.config.ModuleConfig;
import io.vertigo.core.node.config.NodeConfig;

public final class AspectTest extends AbstractTestCaseJU5 {
	private A a;
	private B b;
	private C c;

	@Override
	protected NodeConfig buildNodeConfig() {
		return NodeConfig.builder()
				.addModule(ModuleConfig.builder("aspects")
						.addAspect(OneMoreAspect.class)
						.addAspect(TenMoreAspect.class)
						.build())
				.addModule(ModuleConfig.builder("components")
						.addComponent(Computer.class, ComputerImpl.class)
						.addComponent(A.class)
						.addComponent(B.class, BImpl.class)
						.addComponent(C.class)
						.addComponent(F.class)
						.addComponent(G.class)
						.build())
				.build();
	}

	@Test
	public void testNo() {
		final Computer computer = getApp().getComponentSpace().resolve(Computer.class);
		assertEquals(66, computer.no(66));
	}

	@Test
	public void testOneMoreOnMethod() {
		final Computer comp = getApp().getComponentSpace().resolve(Computer.class);
		//The aspect OneMore adds 1 to the sum of 2 and 3.
		assertEquals(6, comp.sum(2, 3));
	}

	@Test
	public void testOneMoreOnClass() {
		final F f = getApp().getComponentSpace().resolve(F.class);
		//The aspect OneMore on the class adds 1 to each method. The aspects on a method add their value too.
		assertEquals(11, f.getValue(10));
		assertEquals(12, f.getValue2(10));
		assertEquals(22, f.getValue3(10));

	}

	@Test
	public void testOneMoreOnConstructorInjectedComponent() {
		final G g = getApp().getComponentSpace().resolve(G.class);
		//The aspect applies to a component with a dependency injected by constructor.
		assertEquals(11, g.getValue(10));
		//The proxy keeps the dependency injected by constructor.
		assertEquals(6, g.sumByComputer(2, 3));
	}

	@Test
	public void testOneMoreTenMore() {
		final Computer comp = getApp().getComponentSpace().resolve(Computer.class);
		//The aspects OneMore and TenMore add 1 and 10 to the product of 2 and 3.
		assertEquals(17, comp.multi(2, 3));
	}

	@Test
	public void testUnwrapp() {
		final AspectPlugin aopPlugin = getApp().getNodeConfig().bootConfig().aspectPlugin();
		final F f = getApp().getComponentSpace().resolve(F.class);
		// The class F has aspects, so the node gives a proxy. The method unwrap gives back F.
		assertNotEquals(F.class.getName(), f.getClass().getName());
		assertEquals(F.class.getName(), aopPlugin.unwrap(f).getClass().getName());

		// The class A has no aspect.
		final A myA = getApp().getComponentSpace().resolve(A.class);
		assertEquals(A.class.getName(), myA.getClass().getName());
		assertEquals(A.class.getName(), aopPlugin.unwrap(myA).getClass().getName());

	}

	@Override
	protected void doAfterTearDown() {
		if (a != null) {
			assertTrue(a.isInitialized());
			assertTrue(a.isFinalized());
		}
		if (b != null) {
			assertTrue(b.isInitialized());
			assertTrue(b.isFinalized());
		}
		if (c != null) {
			assertTrue(c.isInitialized());
			assertTrue(c.isFinalized());
		}
	}

	@Test
	public void testNonProxiedWithAnnotation() {
		a = getApp().getComponentSpace().resolve("a", A.class);
		assertTrue(a.isInitialized());
		assertFalse(a.isFinalized());
	}

	@Test
	public void testProxyWithInterface() {
		b = getApp().getComponentSpace().resolve(B.class);
		assertTrue(b.isInitialized());
		assertFalse(b.isFinalized());
	}

	@Test
	public void testProxyWithObjectInterface() {
		c = getApp().getComponentSpace().resolve("c", C.class);
		assertTrue(c.isInitialized());
		assertFalse(c.isFinalized());
	}

	@Test
	public void testBeanMyException() {
		Assertions.assertThrows(MyException.class,
				() -> {
					a = getApp().getComponentSpace().resolve("a", A.class);
					a.throwMyException();
				});
	}

	@Test
	public void testProxyWithInterfaceMyException() {
		Assertions.assertThrows(MyException.class,
				() -> {
					b = getApp().getComponentSpace().resolve("b", B.class);
					b.throwMyException();
				});
	}
}
