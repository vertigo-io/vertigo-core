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
package io.vertigo.core.resource;

import java.net.URL;

import io.vertigo.core.node.component.Manager;

/**
 * Resolves the URL of a resource, for example a file of the classpath or a local file.
 *
 * @author pchretien
 */
public interface ResourceManager extends Manager {
	/**
	 * The resource must exist: else the method throws an exception.
	 *
	 * @param resource a classpath path, a file path or a URL: the plugins of the node decide which forms they accept
	 */
	URL resolve(final String resource);

}
