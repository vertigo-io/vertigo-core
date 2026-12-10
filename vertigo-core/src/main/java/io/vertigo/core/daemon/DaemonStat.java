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
package io.vertigo.core.daemon;

/**
 * The stat of one daemon: the count of its runs, of its successes and of its failures, and its status.
 *
 * @author pchretien
 */
public interface DaemonStat {
	enum Status {
		/** The daemon waits for its next run. */
		pending,
		/** A run of the daemon is in progress. */
		running
	}

	String getDaemonName();

	int getDaemonPeriodInSecond();

	/**
	 * The count of the finished runs: the successes plus the failures.
	 */
	long getCount();

	long getSuccesses();

	long getFailures();

	Status getStatus();

	/**
	 * False when the daemon has no finished run yet.
	 */
	boolean isLastExecSuccess();
}
