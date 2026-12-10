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

import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.VSystemException;
import io.vertigo.core.lang.WrappedException;

/**
 * Reads and writes a property of an object by its name, with the getter and the setter of the property.
 *
 * @author pchretien
 */
public final class BeanUtil {
	private static final int BEAN_INFOS_MAX_SIZE = 250;
	private static final Map<Class<?>, BeanInfo> BEAN_INFOS = new ConcurrentHashMap<>();

	private BeanUtil() {
		// Private constructor to prevent instantiation
	}

	/**
	 * Calls the getter, for example getName() for the property name.
	 * For a record, calls the accessor with the same name, for example name().
	 *
	 * @param propertyName a simple name: the dot notation, as in country.name, is refused
	 * @throws VSystemException when the class has no getter, or no accessor, for the property
	 */
	public static Object getValue(final Object object, final String propertyName) {
		Assertion.check()
				.isNotNull(object)
				.isNotNull(propertyName)
				.isTrue(propertyName.indexOf('.') == -1, "the dot notation is forbidden");
		//-----
		if (object.getClass().isRecord()) {
			//record accessors do not follow the JavaBean convention (no 'get' prefix), so java.beans.Introspector cannot see them
			try {
				return ClassUtil.invoke(object, object.getClass().getMethod(propertyName));
			} catch (final NoSuchMethodException e) {
				throw new VSystemException(e, "No accessor found for property '{0}' on record '{1}'", propertyName, object.getClass().getName());
			}
		}
		final PropertyDescriptor pd = getPropertyDescriptor(propertyName, object.getClass());
		final Method readMethod = pd.getReadMethod();
		if (readMethod == null) {
			throw new VSystemException("No getter found for property '{0}' on class '{1}'", propertyName, object.getClass().getName());
		}
		return ClassUtil.invoke(object, readMethod);
	}

	/**
	 * Calls the setter, for example setName(value) for the property name.
	 * A record is refused, because it is immutable.
	 *
	 * @param propertyName a simple name: the dot notation, as in country.name, is refused
	 * @throws VSystemException when the class has no setter for the property
	 */
	public static void setValue(final Object object, final String propertyName, final Object value) {
		Assertion.check()
				.isNotNull(object)
				.isNotNull(propertyName)
				.isTrue(propertyName.indexOf('.') == -1, "the dot notation is forbidden")
				.isFalse(object.getClass().isRecord(), "Can't set property '{0}' on record '{1}' : records are immutable", propertyName, object.getClass().getName());
		//-----
		final PropertyDescriptor pd = getPropertyDescriptor(propertyName, object.getClass());
		final Method writeMethod = pd.getWriteMethod();
		if (writeMethod == null) {
			throw new VSystemException("No setter found for property '{0}' on class '{1}'", propertyName, object.getClass().getName());
		}
		ClassUtil.invoke(object, writeMethod, value);
	}

	private static BeanInfo getBeanInfo(final Class<?> beanClass) throws IntrospectionException {
		BeanInfo beanInfo = BEAN_INFOS.get(beanClass);
		if (beanInfo == null) {
			if (BEAN_INFOS.size() > BEAN_INFOS_MAX_SIZE) {
				BEAN_INFOS.clear();
				// to avoid a memory leak, for example with proxy classes
			}
			// stop at Object, so that getClass() does not give a class property
			beanInfo = Introspector.getBeanInfo(beanClass, Object.class);
			BEAN_INFOS.put(beanClass, beanInfo);
		}
		return beanInfo;
	}

	/**
	 * @param propertyName the name with a lower-case first letter: getURL() gives uRL
	 * @throws VSystemException when the class has no property with this name
	 */
	public static PropertyDescriptor getPropertyDescriptor(final String propertyName, final Class<?> beanClass) {
		Assertion.check()
				.isNotBlank(propertyName)
				.isNotNull(beanClass);
		//---
		final PropertyDescriptor[] descriptors = getPropertyDescriptors(beanClass);
		for (final PropertyDescriptor propertyDescriptor : descriptors) {
			if (propertyName.equals(StringUtil.first2LowerCase(propertyDescriptor.getName()))) {
				return propertyDescriptor;
			}
		}
		throw new VSystemException("No method found for property '{0}' on class '{1}'", propertyName, beanClass.getName());
	}

	private static PropertyDescriptor[] getPropertyDescriptors(final Class<?> beanClass) {
		try {
			return getBeanInfo(beanClass).getPropertyDescriptors();
		} catch (final IntrospectionException e) {
			throw WrappedException.wrap(e, "Error introspecting properties on class {0}", beanClass);
		}
	}
}
