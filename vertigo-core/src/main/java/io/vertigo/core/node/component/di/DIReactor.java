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
package io.vertigo.core.node.component.di;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import io.vertigo.core.lang.Assertion;

/**
 * Sorts the components in the order of their dependencies: each component comes after the components that it needs.
 * - add the components in any order, with their id and their impl class
 * - add the ids of the components that already exist as parents
 * - an id can be added only once
 *
 * @author pchretien
 */
public final class DIReactor {
	// The ids of all the components, parents included
	private final Set<String> allComponentInfos = new HashSet<>();
	private final List<DIComponentInfo> diComponentInfos = new ArrayList<>();
	private final Set<String> parentComponentInfos = new HashSet<>();

	private void check(final String id) {
		//The id must be unique
		if (allComponentInfos.contains(id)) {
			throw new DIException("Two components with the same id :'" + id + "'");
		}
	}

	public DIReactor addComponent(final String id, final Class<?> implClass) {
		Assertion.check()
				.isNotBlank(id)
				.isNotNull(implClass);
		//---
		return addComponent(id, implClass, Collections.emptySet());
	}

	/**
	 * @param params the names of the local params: the reactor does not count them as dependencies
	 */
	public DIReactor addComponent(final String id, final Class<?> implClass, final Set<String> params) {
		Assertion.check()
				.isNotBlank(id)
				.isNotNull(implClass)
				.isNotNull(params);
		//---
		final DIComponentInfo diComponentInfo = new DIComponentInfo(id, implClass, params);
		check(diComponentInfo.id());
		allComponentInfos.add(diComponentInfo.id());
		diComponentInfos.add(diComponentInfo);
		return this;
	}

	/**
	 * Adds the id of a component that already exists, so the other components can depend on it.
	 */
	public DIReactor addParent(final String id) {
		Assertion.check().isNotBlank(id);
		//---
		check(id);
		allComponentInfos.add(id);
		parentComponentInfos.add(id);
		return this;
	}

	/**
	 * Fails when a required dependency is missing, or when the dependencies make a cycle.
	 *
	 * @return the ids of the added components, in the order of their dependencies. The parents are not in the list.
	 */
	public List<String> proceed() {
		//-----
		//1. Check that each required dependency exists
		final StringBuilder missing = new StringBuilder();
		for (final DIComponentInfo componentInfo : diComponentInfos) {
			for (final DIDependency dependency : componentInfo.dependencies()) {
				// A required dependency with an unknown id is missing.
				if (dependency.isRequired() && !allComponentInfos.contains(dependency.getName())) {
					missing.append(dependency).append(" (referenced by ").append(componentInfo).append("), ");
				}
			}
		}
		if (missing.length() > 0) {
			throw new DIException("Components or params not found :" + missing.toString() + "\n\tLoaded components/params : " + diComponentInfos);
		}
		//-----
		//2. Sort the components
		final List<DIComponentInfo> unsorted = new ArrayList<>(diComponentInfos);
		// The ids of the sorted components
		final List<String> sorted = new ArrayList<>();

		// The parents count as sorted.
		// The loop sorts the new components.
		while (!unsorted.isEmpty()) {
			final int countSorted = sorted.size();
			for (final Iterator<DIComponentInfo> iterator = unsorted.iterator(); iterator.hasNext();) {
				final DIComponentInfo componentInfo = iterator.next();
				final boolean solved = isSolved(componentInfo, parentComponentInfos, allComponentInfos, sorted);
				if (solved) {
					// All the dependencies of the component are sorted:
					// - add its id to the sorted ids
					// - remove it from the unsorted components
					sorted.add(componentInfo.id());
					iterator.remove();
				}
			}
			// If a pass sorts no component, there is a cycle.
			if (countSorted == sorted.size()) {
				// A cycle exists.
				throw new DIException("Dependencies can't be solved on components (maybe a cyclic dependency) :" + unsorted);
			}
		}
		//-----
		//3. Give the ids, not the DIComponentInfo objects
		return Collections.unmodifiableList(sorted);

	}

	private static boolean isSolved(final DIComponentInfo componentInfo, final Set<String> parentComponentInfos, final Set<String> allComponentInfos, final List<String> sorted) {
		// A component is sorted when each of its dependencies is sorted.
		for (final DIDependency dependency : componentInfo.dependencies()) {
			if (!isSolved(dependency, parentComponentInfos, allComponentInfos, sorted)) {
				return false;
			}
		}
		return true;
	}

	private static boolean isSolved(final DIDependency dependency, final Set<String> parentComponentInfos, final Set<String> allComponentInfos, final List<String> sorted) {
		// A dependency is sorted when each id that it targets is sorted, or is a parent.

		if (dependency.isRequired()) {
			return parentComponentInfos.contains(dependency.getName()) || sorted.contains(dependency.getName());
		} else if (dependency.isOptional()) {
			// When the id exists, it must be sorted.
			if (allComponentInfos.contains(dependency.getName())) {
				return sorted.contains(dependency.getName()) || parentComponentInfos.contains(dependency.getName());
			}
			// Otherwise, the Optional stays empty: there is nothing to wait for.
			return true;
		} else if (dependency.isList()) {
			// Each matching id must be sorted.
			for (final String id : allComponentInfos) {
				final boolean match = id.equals(dependency.getName()) || id.startsWith(dependency.getName() + '#');
				if (match && !sorted.contains(id) && !parentComponentInfos.contains(id)) {
					// This id is not sorted yet.
					return false;
				}
			}
			return true;
		}
		throw new IllegalStateException();
	}
}
