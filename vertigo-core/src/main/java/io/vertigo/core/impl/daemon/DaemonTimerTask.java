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
package io.vertigo.core.impl.daemon;

import java.lang.reflect.Field;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import io.vertigo.core.daemon.Daemon;
import io.vertigo.core.lang.Assertion;

/**
 * Runs a daemon once and tells its listener.
 * - an exception of the daemon does not stop the next runs
 * - the task clears the ThreadLocal values of the thread after each run
 *
 * @author mlaroche, pchretien, npiedeloup
 */
final class DaemonTimerTask implements Runnable {
	private static final Logger LOG = LogManager.getLogger(DaemonTimerTask.class);

	private final Daemon daemon;
	private final DaemonListener daemonListener;

	DaemonTimerTask(final DaemonListener daemonListener, final Daemon daemon) {
		Assertion.check()
				.isNotNull(daemonListener)
				.isNotNull(daemon);
		//---
		this.daemon = daemon;
		this.daemonListener = daemonListener;
	}

	@Override
	public void run() {
		try {//without this catch, an exception cancels all the next runs
			daemonListener.onStart();
			//---
			daemon.run();
			//---
			daemonListener.onSuccess();
		} catch (final Exception e) {
			daemonListener.onFailure(e);
		} finally {
			clearAllThreadLocals();
		}
	}

	// a thread of the pool runs many daemons: a ThreadLocal value must not leak into the next run
	private static void clearAllThreadLocals() {
		try {
			final Field threadLocals = Thread.class.getDeclaredField("threadLocals");
			if (threadLocals.trySetAccessible()) {
				threadLocals.setAccessible(true);
				threadLocals.set(Thread.currentThread(), null);
			}
		} catch (final Exception e) {
			LOG.error("Can't fully clean TreadLocals, you may add --add-opens=java.base/java.lang=ALL-UNNAMED to your java cli", e);
			//do not throw: an exception here cancels the next runs; throw new AssertionError(e);
		}
	}
}
