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
package io.vertigo.core.node.component.aspect;

import java.lang.annotation.Annotation;

/**
 * Code that runs around the methods that carry its annotation, for example log, monitoring or transaction.
 *
 * @author pchretien
 */
public interface Aspect {

	/**
	 * Call {@link AspectMethodInvocation#proceed(Object[])} to run the next aspect, and at the end the method.
	 * The aspect can run code before and after this call, and it can change the result.
	 */
	Object invoke(final Object[] args, final AspectMethodInvocation methodInvocation);

	/**
	 * The annotation that marks the classes and the methods for this aspect.
	 * This annotation must carry {@link AspectAnnotation}.
	 * Two aspects cannot share one annotation.
	 */
	Class<? extends Annotation> getAnnotationType();
}
