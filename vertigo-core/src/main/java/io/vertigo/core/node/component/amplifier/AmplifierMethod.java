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
package io.vertigo.core.node.component.amplifier;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;

/**
 * Runs the methods of an {@link io.vertigo.core.node.component.Amplifier} that carry its annotation.
 *
 * @author pchretien
 */
public interface AmplifierMethod {
	/**
	 * The proxy of the amplifier calls this method for each call of an annotated method, after the aspects.
	 */
	Object invoke(final Method method, final Object[] args);

	/**
	 * The annotation that marks the methods of an amplifier for this amplifier method.
	 * This annotation must carry {@link AmplifierMethodAnnotation}.
	 * Two amplifier methods cannot share one annotation.
	 */
	Class<? extends Annotation> getAnnotationType();
}
