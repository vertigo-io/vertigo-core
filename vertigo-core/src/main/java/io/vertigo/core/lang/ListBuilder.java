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
package io.vertigo.core.lang;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Builds a List step by step.
 * - add and addAll throw a NullPointerException on a null element
 * - build() can sort the list and make it unmodifiable
 *
 * @author pchretien
 */
public final class ListBuilder<X> implements Builder<List<X>> {
	private final List<X> list = new ArrayList<>();
	private boolean unmodifiable;
	private Comparator<? super X> myComparator;

	public ListBuilder<X> add(final X value) {
		Assertion.check()
				.isNotNull(value, "Value cannot be null");
		//---
		list.add(value);
		return this;
	}

	public ListBuilder<X> addAll(final Collection<? extends X> values) {
		Assertion.check()
				.isNotNull(values, "Collection cannot be null");
		//---
		values.forEach(this::add);
		return this;
	}

	/**
	 * build() then returns an unmodifiable copy.
	 * Without this call, build() returns the list of the builder itself.
	 */
	public ListBuilder<X> unmodifiable() {
		this.unmodifiable = true;
		return this;
	}

	/**
	 * build() sorts the list with this comparator.
	 * A second call throws an IllegalArgumentException.
	 */
	public ListBuilder<X> sort(final Comparator<? super X> comparator) {
		Assertion.check()
				.isNotNull(comparator)
				.isNull(myComparator, "comparator already set");
		//---
		myComparator = comparator;
		return this;
	}

	@Override
	public List<X> build() {
		if (myComparator != null) {
			list.sort(myComparator);
		}
		return unmodifiable ? List.copyOf(list) : list;
	}
}
