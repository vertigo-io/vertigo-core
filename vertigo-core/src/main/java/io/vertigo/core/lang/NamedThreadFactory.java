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

import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A {@link ThreadFactory} that names each thread with a prefix and a number.
 * - the name has no separator: the prefix worker- gives names such as worker-1
 * - all the factories share one counter, so the numbers of one factory can have gaps
 * - the threads are not daemon threads and have the normal priority, as with {@link Executors#defaultThreadFactory()}
 *
 * @author pchretien
 */
public class NamedThreadFactory implements ThreadFactory {

	// static: all the factories share this counter
	private static final AtomicInteger threadNumber = new AtomicInteger(1);
	private final ThreadGroup group;
	private final String namePrefix;

	/**
	 * The new threads go in the thread group of the thread that creates this factory.
	 */
	public NamedThreadFactory(final String namePrefix) {
		Assertion.check().isNotBlank(namePrefix);
		//---
		group = Thread.currentThread().getThreadGroup();
		this.namePrefix = namePrefix;
	}

	@Override
	public Thread newThread(final Runnable runnable) {
		//code copied from the default factory of Executors
		final Thread t = new Thread(group, runnable, namePrefix + threadNumber.getAndIncrement());
		t.setDaemon(false);
		t.setPriority(Thread.NORM_PRIORITY);
		return t;
	}
}
