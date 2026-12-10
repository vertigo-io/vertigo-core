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

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.vertigo.core.node.component.aspect.AspectAnnotation;

/**
 * Runs each call of the marked method of a component in a new span.
 * - on a class, it applies to all the public methods of the class
 * - the node must register {@link io.vertigo.core.impl.analytics.trace.TraceAspect}
 * - without this aspect, the boot fails
 *
 * @author mlaroche
 */
@Target({ ElementType.METHOD, ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
@AspectAnnotation
public @interface Trace {
	/**
	 * The category of the span, which must match [a-z][a-z0-9]*.
	 */
	String category();

	/**
	 * The name of the span.
	 * When it is blank, the name is the simple name of the declaring class, then ::, then the name of the method.
	 */
	String name() default "";

}
