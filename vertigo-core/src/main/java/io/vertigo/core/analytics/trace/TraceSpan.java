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
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import io.vertigo.core.lang.Assertion;

/**
 * One immutable step of a trace, with its child spans.
 * - when: the start and the end, in milliseconds since the epoch
 * - what: the category, for example sql, and the name, for example /create/movies
 * - data: the measures, the tags and the metadata
 * - the category must match [a-z][a-z0-9]*
 * - the names of the measures and of the tags must match [a-zA-Z][a-zA-Z0-9_-]+
 *
 * @author pchretien, npiedeloup
 */
public final class TraceSpan {
	private static final Pattern CATEGORY_REGEX = Pattern.compile("[a-z][a-z0-9]*");
	private static final Pattern MEASURE_REGEX = Pattern.compile("[a-zA-Z][a-zA-Z0-9_-]+");
	private static final Pattern TAG_REGEX = Pattern.compile("[a-zA-Z][a-zA-Z0-9_-]+");

	public static final String CATEGORY_SEPARATOR = "/";
	private final String category; //for example: sql, page

	private final String name; //for example: accounts/search

	private final long start; //when
	private final long end; //when

	private final Map<String, Double> measures;
	private final Map<String, String> metadatas;
	private final Map<String, String> tags;
	private final List<TraceSpan> childSpans;

	TraceSpan(
			final String category,
			final String name,
			final Instant start,
			final Instant end,
			final Map<String, Double> measures,
			final Map<String, String> metadatas,
			final Map<String, String> tags,
			final List<TraceSpan> childSpans) {
		Assertion.check()
				.isNotNull(category, "the category is required")
				.isNotNull(name, "the name is required")
				.isNotNull(start, "the start is required")
				.isNotNull(end, "the end is required")
				.isNotNull(measures, "the measures are required")
				.isNotNull(metadatas, "the metadatas are required")
				.isNotNull(tags, "the tags are required")
				.isNotNull(childSpans, "the child spans are required");
		//---
		checkRegex(category, CATEGORY_REGEX, "process type");
		measures.keySet()
				.forEach(measureName -> checkRegex(measureName, MEASURE_REGEX, "measure name"));
		tags.keySet()
				.forEach(tagName -> checkRegex(tagName, TAG_REGEX, "metadata name"));
		//---
		this.category = category;
		this.name = name;
		this.start = start.toEpochMilli();
		this.end = end.toEpochMilli();
		this.measures = Map.copyOf(measures);
		this.metadatas = Map.copyOf(metadatas);
		this.tags = Map.copyOf(tags);
		this.childSpans = List.copyOf(childSpans);
	}

	/**
	 * The span starts now and ends when the builder builds it.
	 */
	public static TraceSpanBuilder builder(final String category, final String name) {
		Assertion.check()
				.isNotBlank(category)
				.isNotBlank(name);
		//---
		return new TraceSpanBuilder(category, name);
	}

	public static TraceSpanBuilder builder(final String category, final String name, final Instant start, final Instant end) {
		Assertion.check()
				.isNotBlank(category)
				.isNotBlank(name)
				.isNotNull(start)
				.isNotNull(end);
		//---
		return new TraceSpanBuilder(category, name, start, end);
	}

	private static void checkRegex(final String s, final Pattern pattern, final String info) {
		if (!pattern.matcher(s).matches()) {
			throw new IllegalArgumentException(info + " " + s + " must match regex :" + pattern.pattern());
		}
	}

	public String getName() {
		return name;
	}

	public String getCategory() {
		return category;
	}

	public long getDurationMillis() {
		return end - start;
	}

	/**
	 * @return the start, in milliseconds since the epoch
	 */
	public long getStart() {
		return start;
	}

	/**
	 * @return the end, in milliseconds since the epoch
	 */
	public long getEnd() {
		return end;
	}

	public Map<String, Double> getMeasures() {
		return measures;
	}

	public Map<String, String> getMetadatas() {
		return metadatas;
	}

	public Map<String, String> getTags() {
		return tags;
	}

	public List<TraceSpan> getChildSpans() {
		return childSpans;
	}

	@Override
	public String toString() {
		return "{category :" + category + ", name :" + name + "}";
	}
}
