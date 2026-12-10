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
package io.vertigo.core.impl.analytics.trace;

import jakarta.inject.Inject;

import io.vertigo.core.analytics.AnalyticsManager;
import io.vertigo.core.analytics.trace.Trace;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.aspect.Aspect;
import io.vertigo.core.node.component.aspect.AspectMethodInvocation;
import io.vertigo.core.util.StringUtil;

/**
 * Runs each call of a method marked with {@link Trace} in a trace of the {@link AnalyticsManager}.
 * - the annotation of the method has priority over the annotation of its class
 * - a blank name in the annotation gives this span name: the simple name of the declaring class, then ::, then the name of the method
 *
 * @author jmforhan
 */
public final class TraceAspect implements Aspect {
	private final AnalyticsManager analyticsManager;

	@Inject
	public TraceAspect(final AnalyticsManager analyticsManager) {
		Assertion.check().isNotNull(analyticsManager);
		//---
		this.analyticsManager = analyticsManager;
	}

	@Override
	public Class<Trace> getAnnotationType() {
		return Trace.class;
	}

	@Override
	public Object invoke(final Object[] args, final AspectMethodInvocation invocation) {
		//the annotation of the method has priority over the annotation of the class
		final Trace analytics = invocation.getMethod().getAnnotation(Trace.class) == null ? invocation.getMethod().getDeclaringClass().getAnnotation(Trace.class)
				: invocation.getMethod().getAnnotation(Trace.class);

		final String name = StringUtil.isBlank(analytics.name()) ? invocation.getMethod().getDeclaringClass().getSimpleName() + "::" + invocation.getMethod().getName() : analytics.name();
		return analyticsManager.traceWithReturn(
				analytics.category(),
				name,
				tracer -> invocation.proceed(args));
	}
}
