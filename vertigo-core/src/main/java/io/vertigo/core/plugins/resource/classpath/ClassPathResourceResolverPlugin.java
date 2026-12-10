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
package io.vertigo.core.plugins.resource.classpath;

import java.net.URL;

import io.vertigo.core.impl.resource.ResourceResolverPlugin;
import io.vertigo.core.lang.Assertion;

/**
 * {@link ResourceResolverPlugin} for the classpath: the resource is a path from the root of the classpath.
 *
 * @author prahmoune
 */
public final class ClassPathResourceResolverPlugin implements ResourceResolverPlugin {

	@Override
	public URL resolve(final String resource) {
		Assertion.check().isNotNull(resource);
		//-----
		try {
			//the class loader resolves from the root of the classpath, getClass().getResource resolves from the package of the class
			return getClassLoader().getResource(resource);
		} catch (final RuntimeException e) { //getResource throws an exception for an invalid name
			return null;
		}
	}

	private static ClassLoader getClassLoader() {
		//the context class loader of the current thread
		return Thread.currentThread().getContextClassLoader();
	}
}
