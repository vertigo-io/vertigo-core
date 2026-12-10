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

import java.io.File;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.JarURLConnection;
import java.net.URL;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import io.vertigo.core.util.ClassUtil;

/**
 * Selects classes, methods and fields by reflection, in a chain of calls.
 * - from() sets the scope: a package, one class or a collection of classes
 * - filterClasses, filterMethods and filterFields add predicates
 * - findClasses, findMethods and findFields return the result
 *
 * Example:
 * ClassSelector.from("com.example")
 *   .filterClasses(ClassConditions.annotatedWith(MyAnnotation.class))
 *   .filterMethods(MethodConditions.annotatedWith(MyMethodAnnotation.class))
 *   .findMethods();
 *
 * @author mlaroche
 */
public final class ClassSelector {
	private static final Predicate ALWAYS_TRUE = o -> true;
	private final Set<Class> classes;

	private Predicate<Method> methodPredicates = ALWAYS_TRUE;
	private Predicate<Class> classPredicates = ALWAYS_TRUE;
	private Predicate<Field> fieldPredicates = ALWAYS_TRUE;

	private ClassSelector(final Set<Class> classes) {
		Assertion.check().isNotNull(classes);
		//---
		this.classes = classes;
	}

	public static ClassSelector from(final Collection<Class> classes) {
		Assertion.check().isNotNull(classes);
		//---
		return new ClassSelector(new HashSet(classes));
	}

	public static ClassSelector from(final Class clazz) {
		Assertion.check().isNotNull(clazz);
		//---
		return from(Set.of(clazz));
	}

	/**
	 * The scope is the classes of the package and of its sub-packages.
	 * The context class loader finds them in directories and in jar files.
	 * Each class is loaded and initialized.
	 */
	public static ClassSelector from(final String packageName) {
		Assertion.check().isNotBlank(packageName);
		// ---
		final String packagePath = packageName.replace('.', '/');
		final Set<Class> classes = new HashSet<>();
		try {
			final ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
			final Enumeration<URL> resources = classLoader.getResources(packagePath);
			while (resources.hasMoreElements()) {
				final URL resource = resources.nextElement();
				if ("file".equals(resource.getProtocol())) {
					scanDirectory(new File(resource.toURI()), packageName, classes);
				} else if ("jar".equals(resource.getProtocol())) {
					scanJar(resource, packagePath, classes);
				}
			}
		} catch (final Exception e) {
			throw WrappedException.wrap(e);
		}
		return from(classes);
	}

	private static void scanDirectory(final File directory, final String packageName, final Set<Class> classes) {
		if (!directory.exists()) {
			return;
		}
		final File[] files = directory.listFiles();
		if (files == null) {
			return;
		}
		for (final File file : files) {
			if (file.isDirectory()) {
				scanDirectory(file, packageName + "." + file.getName(), classes);
			} else if (file.getName().endsWith(".class") && !file.getName().equals("package-info.class") && !file.getName().equals("module-info.class")) {
				final String className = packageName + "." + file.getName().substring(0, file.getName().length() - 6);
				classes.add(ClassUtil.classForName(className));
			}
		}
	}

	private static void scanJar(final URL resource, final String packagePath, final Set<Class> classes) throws IOException {
		final JarURLConnection jarConnection = (JarURLConnection) resource.openConnection();
		try (final JarFile jar = jarConnection.getJarFile()) {
			final Enumeration<JarEntry> entries = jar.entries();
			while (entries.hasMoreElements()) {
				final JarEntry entry = entries.nextElement();
				final String name = entry.getName();
				if (name.startsWith(packagePath + "/") && name.endsWith(".class")
						&& !name.endsWith("package-info.class") && !name.endsWith("module-info.class")) {
					final String className = name.substring(0, name.length() - 6).replace('/', '.');
					classes.add(ClassUtil.classForName(className));
				}
			}
		}
	}

	/**
	 * Adds a predicate on the declared fields. All the field predicates must match.
	 * findClasses and findMethods keep a class only when one of its fields matches, or when it declares no field.
	 */
	public ClassSelector filterFields(final Predicate<Field> fieldPredicate) {
		Assertion.check().isNotNull(fieldPredicate);
		// ---
		fieldPredicates = fieldPredicates.and(fieldPredicate);
		return this;
	}

	/**
	 * Adds a predicate on the declared methods. All the method predicates must match.
	 * findClasses and findFields keep a class only when one of its methods matches, or when it declares no method.
	 */
	public ClassSelector filterMethods(final Predicate<Method> methodPredicate) {
		Assertion.check().isNotNull(methodPredicate);
		// ---
		methodPredicates = methodPredicates.and(methodPredicate);
		return this;
	}

	/**
	 * Adds a predicate on the classes. All the class predicates must match.
	 */
	public ClassSelector filterClasses(final Predicate<Class> classPredicate) {
		Assertion.check().isNotNull(classPredicate);
		// ---
		classPredicates = classPredicates.and(classPredicate);
		return this;
	}

	public Collection<Class> findClasses() {
		return classes
				.stream()
				.filter(classPredicates)
				.filter(filterClassesBasedOnMethods())
				.filter(filterClassesBasedOnFields())
				.toList();
	}

	/**
	 * Returns the matching methods that the selected classes declare, each with its class.
	 * Inherited methods are not in the result.
	 */
	public Collection<Tuple<Class, Method>> findMethods() {
		return classes
				.stream()
				.filter(classPredicates)
				.filter(filterClassesBasedOnFields())
				.flatMap(clazz -> Stream.of(clazz.getDeclaredMethods()))
				.filter(methodPredicates)
				.map(method -> Tuple.of(Class.class.cast(method.getDeclaringClass()), method))
				.toList();
	}

	/**
	 * Returns the matching fields that the selected classes declare, each with its class.
	 * Inherited fields are not in the result.
	 */
	public Collection<Tuple<Class, Field>> findFields() {
		return classes
				.stream()
				.filter(classPredicates)
				.filter(filterClassesBasedOnMethods())
				.flatMap(clazz -> Stream.of(clazz.getDeclaredFields()))
				.filter(fieldPredicates)
				.map(field -> Tuple.of(Class.class.cast(field.getDeclaringClass()), field))
				.toList();
	}

	private Predicate<Class> filterClassesBasedOnMethods() {
		return clazz -> {
			//With no method predicate, do not load the declared methods
			if (ALWAYS_TRUE.equals(methodPredicates) || clazz.getDeclaredMethods().length == 0) {
				// no method predicate,
				// or no declared method,
				// so keep the class
				return true;
			}
			// keep the class when one of its declared methods matches
			return Stream.of(clazz.getDeclaredMethods()).anyMatch(methodPredicates);
		};
	}

	private Predicate<Class> filterClassesBasedOnFields() {
		return clazz -> {
			//With no field predicate, do not load the declared fields
			if (ALWAYS_TRUE.equals(fieldPredicates) || clazz.getDeclaredFields().length == 0) {
				// no field predicate,
				// or no declared field,
				// so keep the class
				return true;
			}
			// keep the class when one of its declared fields matches
			return Stream.of(clazz.getDeclaredFields()).anyMatch(fieldPredicates);
		};
	}

	/**
	 * Predicates for {@link ClassSelector#filterMethods}.
	 */
	public static final class MethodConditions {
		private MethodConditions() {
			//stateless
		}

		public static Predicate<Method> annotatedWith(final Class<? extends Annotation> annotationClass) {
			Assertion.check().isNotNull(annotationClass);
			//---
			return method -> method.getAnnotationsByType(annotationClass).length > 0;
		}
	}

	/**
	 * Predicates for {@link ClassSelector#filterFields}.
	 */
	public static final class FieldConditions {
		private FieldConditions() {
			//stateless
		}

		public static Predicate<Field> annotatedWith(final Class<? extends Annotation> annotationClass) {
			Assertion.check().isNotNull(annotationClass);
			//---
			return field -> field.getAnnotationsByType(annotationClass).length > 0;
		}
	}

	/**
	 * Predicates for {@link ClassSelector#filterClasses}.
	 */
	public static final class ClassConditions {
		private ClassConditions() {
			//stateless
		}

		public static Predicate<Class> annotatedWith(final Class<? extends Annotation> annotationClass) {
			Assertion.check().isNotNull(annotationClass);
			//---
			return clazz -> clazz.getAnnotationsByType(annotationClass).length > 0;
		}

		/**
		 * Matches the classes that extend or implement clazz, and clazz itself.
		 */
		public static Predicate<Class> subTypeOf(final Class clazz) {
			Assertion.check().isNotNull(clazz);
			//---
			return clazz::isAssignableFrom;
		}

		/**
		 * Matches the abstract classes, but not the interfaces.
		 */
		public static Predicate<Class> isAbstract() {
			return clazz -> !clazz.isInterface() && Modifier.isAbstract(clazz.getModifiers());
		}

		/**
		 * Matches the interfaces, and the annotation types too.
		 */
		public static Predicate<Class> interfaces() {
			return Class::isInterface;
		}
	}
}
