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

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;

/**
 * Builds a span, then logs it at INFO level in the logger of its category.
 *
 * @author pchretien, npiedeloup
 */
public final class TraceSpanBuilder implements Builder<TraceSpan> {

	private static final String SUCCESS_MEASURE = "success";
	private static final String EXCEPTION_TAG = "exception";

	private final String myCategory;
	private final Instant start;
	private Instant myEnd;

	private final String myName;

	private final Map<String, Double> measures = new HashMap<>();
	private final Map<String, String> metadatas = new HashMap<>();
	private final Map<String, String> tags = new HashMap<>();

	private Boolean succeeded; //null: no mark
	private Throwable causeException; //null: no mark, or no cause

	private final List<TraceSpan> childSpans = new ArrayList<>();

	TraceSpanBuilder(final String category, final String name) {
		Assertion.check()
				.isNotBlank(category, "the span category is required")
				.isNotBlank(name, "the span name is required");
		//---
		myCategory = category;
		myName = name;

		start = Instant.now();
	}

	TraceSpanBuilder(final String category, final String name, final Instant start, final Instant end) {
		Assertion.check()
				.isNotBlank(category, "the span category is required")
				.isNotBlank(name, "the span name is required")
				.isNotNull(start, "the span start is required")
				.isNotNull(end, "the span end is required");
		//---
		myCategory = category;
		myName = name;

		this.start = start;
		myEnd = end;
	}

	/**
	 * Adds the value to the measure. A new measure starts at zero.
	 */
	public TraceSpanBuilder incMeasure(final String name, final double value) {
		Assertion.check().isNotBlank(name, "Measure name is required");
		//---
		final Double lastmValue = measures.get(name);
		measures.put(name, lastmValue == null ? value : value + lastmValue);
		return this;
	}

	public TraceSpanBuilder withMeasure(final String name, final double value) {
		Assertion.check().isNotBlank(name, "measure name is required");
		//---
		measures.put(name, value);
		return this;
	}

	/**
	 * A blank value removes the metadata.
	 */
	public TraceSpanBuilder withMetadata(final String name, final String value) {
		Assertion.check()
				.isNotBlank(name, "metadata name is required")
				.isNotNull(value, "metadata value is required");
		//---------------------------------------------------------------------
		if (value.isBlank()) {
			metadatas.remove(name);
		} else {
			metadatas.put(name, value);
		}
		return this;
	}

	/**
	 * A blank value removes the tag.
	 */
	public TraceSpanBuilder withTag(final String name, final String value) {
		Assertion.check()
				.isNotBlank(name, "tag name is required")
				.isNotNull(value, "tag value is required");
		//---
		if (value.isBlank()) {
			tags.remove(name);
		} else {
			tags.put(name, value);
		}
		return this;
	}

	/**
	 * The built span gets the measure success with the value 100.
	 * Only the last mark counts.
	 */
	public TraceSpanBuilder markAsSucceeded() {
		// only the last mark counts: remove the cause of a previous failure
		causeException = null;
		succeeded = true;
		return this;
	}

	/**
	 * The built span gets the measure success with the value 0.
	 * If t is not null, the span also gets the tag exception with the class name of t.
	 * Only the last mark counts.
	 */
	public TraceSpanBuilder markAsFailed(final Throwable t) {
		// t can be null
		// only the last mark counts
		succeeded = false;
		causeException = t;
		return this;
	}

	public TraceSpanBuilder addChildSpan(final TraceSpan childSpan) {
		Assertion.check().isNotNull(childSpan, "the child span is required ");
		//---
		childSpans.add(childSpan);
		return this;
	}

	@Override
	public TraceSpan build() {
		final Instant end = myEnd != null ? myEnd : Instant.now();

		if (succeeded != null) {
			withMeasure(SUCCESS_MEASURE, succeeded ? 100 : 0);
		}
		if (causeException != null) {
			withTag(EXCEPTION_TAG, causeException.getClass().getName());
		}

		final var traceSpan = new TraceSpan(
				myCategory,
				myName,
				start,
				end,
				measures,
				metadatas,
				tags,
				childSpans);

		logSpan(traceSpan);
		return traceSpan;
	}

	private static void logSpan(final TraceSpan span) {
		final var logger = LogManager.getLogger(span.getCategory());
		if (logger.isInfoEnabled()) {
			final boolean hasMeasures = !span.getMeasures().isEmpty();
			final boolean hasMetadatas = !span.getMetadatas().isEmpty();
			final boolean hasTags = !span.getTags().isEmpty();
			final Double successValue = span.getMeasures().get(SUCCESS_MEASURE);
			final Boolean succeeded = successValue == null ? null : successValue > 0;

			final String info = new StringBuilder()
					.append("Finish ")
					.append(span.getName())
					.append(succeeded == null ? " with unknown success status" : succeeded ? " successfully" : " with error")
					.append(" in (")
					.append(span.getDurationMillis())
					.append(" ms)")
					.append(hasMeasures ? " measures:" + span.getMeasures() : "")
					.append(hasMetadatas ? " metadatas:" + span.getMetadatas() : "")
					.append(hasTags ? " tags:" + span.getTags() : "")
					.toString();
			logger.info(info);
		}

	}

}
