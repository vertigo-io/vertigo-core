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

/**
 * Adds measures, tags and metadata to the span of the current trace.
 *
 * @author pchretien, npiedeloup
 */
public interface Tracer {
	/**
	 * Adds the value to the measure. A new measure starts at zero.
	 *
	 * @param name must match [a-zA-Z][a-zA-Z0-9_-]+
	 */
	Tracer incMeasure(final String name, final double value);

	/**
	 * @param name must match [a-zA-Z][a-zA-Z0-9_-]+
	 */
	Tracer setMeasure(final String name, final double value);

	/**
	 * A blank value removes the metadata.
	 */
	Tracer setMetadata(final String name, final String value);

	/**
	 * A blank value removes the tag.
	 *
	 * @param name must match [a-zA-Z][a-zA-Z0-9_-]+
	 */
	Tracer setTag(final String name, final String value);
}
