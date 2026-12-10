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

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Stack;
import java.util.function.Consumer;
import java.util.function.Function;

import io.vertigo.core.analytics.trace.TraceSpan;
import io.vertigo.core.analytics.trace.Tracer;
import io.vertigo.core.lang.Assertion;

/**
 * Keeps a stack of open tracers for each thread.
 * - a new trace on a thread with an open trace makes a child span
 * - a thread can have at most 100 open tracers
 * - each new tracer gets the context tags of its thread
 *
 * @author pchretien
 */
public final class TracerProviderUtil {

	private TracerProviderUtil() {
		//private
	}

	// the open tracers of the current thread: the last one is the current tracer
	private static final ThreadLocal<Stack<TracerImpl>> THREAD_LOCAL_PROCESS = new ThreadLocal<>();

	// the context tags of the current thread: each new tracer of the thread gets them
	private static final ThreadLocal<Map<String, String>> THREAD_LOCAL_PROCESS_CONTEXT = new ThreadLocal<>();

	/**
	 * Runs the consumer in a new tracer, then closes the tracer.
	 * If the consumer throws an exception, the method marks the span as failed and throws the exception again.
	 *
	 * @param onCloseConsumer gets the span when it ends, if it is a root span
	 */
	public static void trace(final String category, final String name, final Consumer<Tracer> consumer, final Consumer<TraceSpan> onCloseConsumer) {
		Assertion.check()
				.isNotBlank(category)
				.isNotBlank(name)
				.isNotNull(consumer)
				.isNotNull(onCloseConsumer);
		//---
		try (TracerImpl tracer = createTracer(category, name, onCloseConsumer)) {
			try {
				consumer.accept(tracer);
				tracer.markAsSucceeded();
			} catch (final Exception e) {
				tracer.markAsFailed(e);
				throw e;
			}
		}
	}

	/**
	 * Same as {@link #trace}, but returns the result of the function.
	 */
	public static <O> O traceWithReturn(final String category, final String name, final Function<Tracer, O> function, final Consumer<TraceSpan> onCloseConsumer) {
		Assertion.check()
				.isNotBlank(category)
				.isNotBlank(name)
				.isNotNull(function)
				.isNotNull(onCloseConsumer);
		//---
		try (final TracerImpl tracer = createTracer(category, name, onCloseConsumer)) {
			try {
				final O result = function.apply(tracer);
				tracer.markAsSucceeded();
				return result;
			} catch (final Exception e) {
				tracer.markAsFailed(e);
				throw e;
			}
		}
	}

	/**
	 * @return the last open tracer of the current thread, or empty if no trace is open
	 */
	public static Optional<Tracer> getCurrentTracer() {
		return doGetCurrentTracer().map(Function.identity()); // convert impl to api
	}

	/**
	 * Each tracer that starts later on the current thread gets this tag.
	 * The tag stays until {@link #clearContextTags()}.
	 */
	public static void addContextTag(final String key, final String value) {
		Assertion.check()
				.isNotBlank(key)
				.isNotBlank(value);
		//---
		if (THREAD_LOCAL_PROCESS_CONTEXT.get() == null) {
			THREAD_LOCAL_PROCESS_CONTEXT.set(new HashMap<>());
		}
		THREAD_LOCAL_PROCESS_CONTEXT.get().put(key, value);
	}

	public static void clearContextTags() {
		THREAD_LOCAL_PROCESS_CONTEXT.remove();
	}

	private static Optional<TracerImpl> doGetCurrentTracer() {
		if (THREAD_LOCAL_PROCESS.get() == null || THREAD_LOCAL_PROCESS.get().isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(THREAD_LOCAL_PROCESS.get().peek());
	}

	private static void push(final TracerImpl analyticstracer) {
		Assertion.check().isNotNull(analyticstracer);
		//---
		if (THREAD_LOCAL_PROCESS.get() == null) {
			THREAD_LOCAL_PROCESS.set(new Stack<>());
		}
		Assertion.check().isTrue(THREAD_LOCAL_PROCESS.get().size() < 100, "More than 100 process deep. All processes must be closed.");
		THREAD_LOCAL_PROCESS.get().push(analyticstracer);
	}

	private static Optional<TracerImpl> removeCurrentAndGetParentTracer() {
		THREAD_LOCAL_PROCESS.get().pop();
		final Optional<TracerImpl> parentOpt = doGetCurrentTracer();
		if (parentOpt.isEmpty()) {
			THREAD_LOCAL_PROCESS.remove();
		}
		return parentOpt;
	}

	private static TracerImpl createTracer(final String category, final String name, final Consumer<TraceSpan> onCloseConsumer) {
		final TracerImpl analyticsTracer = new TracerImpl(category, name, onCloseConsumer, TracerProviderUtil::removeCurrentAndGetParentTracer);
		push(analyticsTracer);

		// add the context tags to the new tracer
		if (THREAD_LOCAL_PROCESS_CONTEXT.get() != null) {
			THREAD_LOCAL_PROCESS_CONTEXT.get().forEach(analyticsTracer::setTag);
		}

		return analyticsTracer;
	}

}
