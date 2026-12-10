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
package io.vertigo.core.util;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.WrappedException;

/**
 * Creates instances and reads the structure of classes by reflection.
 * - a checked exception of the reflection API is wrapped in a {@link WrappedException}
 * - an unchecked exception from a called constructor or method is thrown as it is
 *
 * @author pchretien
 */
public final class ClassUtil {
	private static final Class<?>[] EMPTY_CLAZZ_ARRAY = new Class[0];

	private ClassUtil() {
		// private constructor
	}

	/**
	 * Creates an instance with the public constructor that has no parameter.
	 * Prefer {@link #newInstance(String, Class)} when the type is known.
	 */
	public static Object newInstance(final String javaClassName) {
		final Class<?> javaClass = classForName(javaClassName);
		return newInstance(javaClass);
	}

	/**
	 * Creates an instance with the public constructor that has no parameter.
	 * Throws a ClassCastException when the class is not a subtype of type.
	 */
	public static <J> J newInstance(final String javaClassName, final Class<J> type) {
		final Class<? extends J> javaClass = classForName(javaClassName, type);
		return newInstance(javaClass);
	}

	/**
	 * Creates an instance with the public constructor that has no parameter.
	 */
	public static <J> J newInstance(final Class<J> clazz) {
		final Constructor<? extends J> constructor = findConstructor(clazz);
		return newInstance(constructor, EMPTY_CLAZZ_ARRAY);
	}

	public static <J> J newInstance(final Constructor<J> constructor, final Object[] args) {
		Assertion.check()
				.isNotNull(constructor)
				.isNotNull(args);
		//---
		try {
			return constructor.newInstance(args);
		} catch (final InvocationTargetException e) {
			throw WrappedException.wrap(e, "An error has occurred while invoking the constructor on class : {0} ", constructor.getDeclaringClass());
		} catch (final java.lang.IllegalAccessException e) {
			throw WrappedException.wrap(e, "The constructor on class {0} is not accessible", constructor.getDeclaringClass());
		} catch (final Exception e) {
			throw WrappedException.wrap(e, "Unable to instantiate the class {0}", constructor.getDeclaringClass());
		}
	}

	private static <J> Constructor<J> findConstructor(final Class<J> clazz) {
		return findConstructor(clazz, EMPTY_CLAZZ_ARRAY);
	}

	/**
	 * Finds only a public constructor. Throws a WrappedException when there is none.
	 */
	public static <J> Constructor<J> findConstructor(final Class<J> clazz, final Class<?>[] parameterTypes) {
		Assertion.check()
				.isNotNull(clazz)
				.isNotNull(parameterTypes);
		//---
		try {
			return clazz.getConstructor(parameterTypes);
		} catch (final NoSuchMethodException e) {
			if (parameterTypes.length == 0) {
				// no parameter: a shorter message
				throw WrappedException.wrap(e, "No empty constructor found on {0}", clazz.getSimpleName());
			}
			throw WrappedException.wrap(e, "No constructor found on {0} with signature {1}", clazz.getSimpleName(), Arrays.toString(parameterTypes));
		}
	}

	/**
	 * Loads and initializes the class with the context class loader.
	 * Throws a WrappedException when the class is not found.
	 */
	public static Class<?> classForName(final String javaClassName) {
		Assertion.check()
				.isNotBlank(javaClassName);
		//---
		try {
			final ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
			return Class.forName(javaClassName, true, classLoader);
		} catch (final ClassNotFoundException e) {
			throw WrappedException.wrap(e, "Unable to find the class : {0}", javaClassName);
		}
	}

	/**
	 * Loads and initializes the class with the context class loader.
	 * Throws a WrappedException when the class is not found.
	 * Throws a ClassCastException when the class is not a subtype of type.
	 */
	public static <J> Class<? extends J> classForName(final String javaClassName, final Class<J> type) {
		Assertion.check()
				.isNotNull(javaClassName)
				.isNotNull(type);
		//---
		try {
			final ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
			return Class.forName(javaClassName, true, classLoader).asSubclass(type);
		} catch (final ClassNotFoundException e) {
			throw WrappedException.wrap(e, "Unable to find the class : '{0}'", javaClassName);
		} catch (final NoClassDefFoundError e) {
			throw WrappedException.wrap(e, "Unable to load one of the dependent classes of : '{0}'", javaClassName);
		} catch (final ClassCastException e) {
			throw WrappedException.wrap(e, "Class {0} must be a subclass of : {1}", javaClassName, type.getSimpleName());
		}
	}

	/**
	 * @return the result of the method, or null for a void method
	 */
	public static Object invoke(final Object instance, final Method method, final Object... args) {
		Assertion.check()
				.isNotNull(instance)
				.isNotNull(method);
		//---
		try {
			return method.invoke(instance, args);
		} catch (final IllegalAccessException e) {
			throw WrappedException.wrap(e, "Impossible access to method : {0} of {1}", method.getName(), method.getDeclaringClass().getName());
		} catch (final InvocationTargetException e) {
			throw WrappedException.wrap(e, "Error while invoking method : {0} of {1}", method.getName(), method.getDeclaringClass().getName());
		}
	}

	/**
	 * Works on a private field too: the method makes the field accessible first.
	 */
	public static void set(final Object instance, final Field field, final Object value) {
		Assertion.check()
				.isNotNull(instance)
				.isNotNull(field);
		//---
		try {
			field.setAccessible(true);
			field.set(instance, value);
		} catch (final IllegalAccessException e) {
			throw WrappedException.wrap(e, "Impossible access to field : {0} of {1}", field.getName(), field.getDeclaringClass().getName());
		}
	}

	/**
	 * Works on a private field too: the method makes the field accessible first.
	 */
	public static Object get(final Object instance, final Field field) {
		Assertion.check()
				.isNotNull(instance)
				.isNotNull(field);
		//---
		try {
			field.setAccessible(true);
			return field.get(instance);
		} catch (final IllegalAccessException e) {
			throw WrappedException.wrap(e, "Access to field '{0}' of '{1}' is not possible", field.getName(), field.getDeclaringClass().getName());
		}
	}

	/**
	 * Finds only a public method, which can be inherited. Throws a WrappedException when there is none.
	 */
	public static Method findMethod(final Class<?> clazz, final String methodName, final Class<?>... parameterTypes) {
		Assertion.check()
				.isNotNull(clazz)
				.isNotNull(methodName)
				.isNotNull(parameterTypes);
		//---
		try {
			return clazz.getMethod(methodName, parameterTypes);
		} catch (final NoSuchMethodException e) {
			throw WrappedException.wrap(e, "Method '{0}' not found on '{1}'", methodName, clazz.getName());
		}
	}

	/**
	 * Includes the fields of the superclasses, and the private fields.
	 */
	public static Collection<Field> getAllFields(final Class<?> clazz, final Class<? extends Annotation> annotation) {
		Assertion.check()
				.isNotNull(clazz)
				.isNotNull(annotation);
		//---
		return ClassUtil.getAllFields(clazz)
				.stream()
				.filter(field -> field.isAnnotationPresent(annotation))
				.toList();
	}

	/**
	 * Includes the methods of the superclasses, and the private methods.
	 * The default methods of the interfaces are not included.
	 */
	public static Collection<Method> getAllMethods(final Class<?> clazz, final Class<? extends Annotation> annotation) {
		Assertion.check()
				.isNotNull(clazz)
				.isNotNull(annotation);
		//---
		return ClassUtil.getAllMethods(clazz)
				.stream()
				.filter(method -> method.isAnnotationPresent(annotation))
				.toList();
	}

	/**
	 * Includes the fields of the superclasses, and the private fields.
	 *
	 * @return an unmodifiable collection
	 */
	public static Collection<Field> getAllFields(final Class<?> clazz) {
		Assertion.check()
				.isNotNull(clazz);
		//---
		final List<Field> fields = new ArrayList<>();
		final Field[] declaredFields = clazz.getDeclaredFields();
		fields.addAll(Arrays.asList(declaredFields));
		final Class<?> parent = clazz.getSuperclass();
		if (parent != null) {
			fields.addAll(getAllFields(parent));
		}
		return Collections.unmodifiableCollection(fields);
	}

	/**
	 * Includes the methods of the superclasses, and the private methods.
	 * The default methods of the interfaces are not included.
	 *
	 * @return an unmodifiable collection
	 */
	public static Collection<Method> getAllMethods(final Class<?> clazz) {
		Assertion.check()
				.isNotNull(clazz);
		//---
		final List<Method> methods = new ArrayList<>();
		final Method[] declaredMethods = clazz.getDeclaredMethods();
		methods.addAll(Arrays.asList(declaredMethods));
		final Class<?> parent = clazz.getSuperclass();
		if (parent != null) {
			methods.addAll(getAllMethods(parent));
		}
		return Collections.unmodifiableCollection(methods);
	}

	/**
	 * Includes the interfaces of the superclasses, and the interfaces that these interfaces extend.
	 *
	 * @return an unmodifiable set
	 */
	public static Set<Class<?>> getAllInterfaces(final Class<?> clazz) {
		Assertion.check()
				.isNotNull(clazz);
		//---
		Class<?> root = clazz;
		final Set<Class<?>> allInterfaces = new HashSet<>();
		while (root != null) {
			for (final Class<?> intf : root.getInterfaces()) {
				allInterfaces.add(intf);
				for (final Class<?> iIntf : getAllInterfaces(intf)) {
					allInterfaces.add(iIntf);
				}
			}
			root = root.getSuperclass();
		}
		return Collections.unmodifiableSet(allInterfaces);
	}

	/**
	 * Returns the class of the single type argument of a parameter, for example Car for a List of Car.
	 * - a parameterized type argument gives its raw class: Map for a List of Map
	 * - a type with no type argument, or with a wildcard, throws an UnsupportedOperationException
	 *
	 * @param i the index of the parameter in the constructor
	 */
	public static Class<?> getGeneric(final Constructor<?> constructor, final int i) {
		Assertion.check()
				.isNotNull(constructor);
		//---
		return getGeneric(
				constructor.getGenericParameterTypes()[i],
				() -> new UnsupportedOperationException("Generic type detection could not be performed on constructor " + constructor));
	}

	/**
	 * Returns the class of the single type argument of a parameter, for example Car for a List of Car.
	 * - a parameterized type argument gives its raw class: Map for a List of Map
	 * - a type with no type argument, or with a wildcard, throws an UnsupportedOperationException
	 *
	 * @param i the index of the parameter in the method
	 */
	public static Class<?> getGeneric(final Method method, final int i) {
		Assertion.check()
				.isNotNull(method);
		//---
		return getGeneric(
				method.getGenericParameterTypes()[i],
				() -> new UnsupportedOperationException("Generic type detection could not be performed on method " + method.getDeclaringClass() + "." + method.getName()));
	}

	/**
	 * Returns the class of the single type argument of the field, for example Car for a List of Car.
	 * - a parameterized type argument gives its raw class: Map for a List of Map
	 * - a type with no type argument, or with a wildcard, throws an UnsupportedOperationException
	 */
	public static Class<?> getGeneric(final Field field) {
		Assertion.check()
				.isNotNull(field);
		//---
		return getGeneric(field.getGenericType(),
				() -> new UnsupportedOperationException("Generic type detection could not be performed on field " + field.getName()));
	}

	private static Class<?> getGeneric(
			final Type type,
			final Supplier<RuntimeException> exceptionSupplier) {
		Assertion.check()
				.isNotNull(type)
				.isNotNull(exceptionSupplier);
		//---
		if (type instanceof final ParameterizedType parameterizedType) {
			Assertion.check()
					.isTrue(parameterizedType.getActualTypeArguments().length == 1, "There must be exactly one declared generic");
			final Type optionType = parameterizedType.getActualTypeArguments()[0];
			if (optionType instanceof final Class c) {
				return c;
			} else if (optionType instanceof final ParameterizedType p) {
				// the type argument is itself parameterized: return its raw class
				return (Class<?>) p.getRawType();
			}
		}
		throw exceptionSupplier.get();
	}
}
