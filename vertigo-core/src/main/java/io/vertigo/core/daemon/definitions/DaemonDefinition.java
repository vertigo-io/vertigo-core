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
package io.vertigo.core.daemon.definitions;

import java.util.function.Supplier;

import io.vertigo.core.daemon.Daemon;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.definition.AbstractDefinition;
import io.vertigo.core.node.definition.DefinitionPrefix;

/**
 * Tells the {@link io.vertigo.core.daemon.DaemonManager} which daemon to run, and how often.
 *
 * @author mlaroche, pchretien, npiedeloup
 */
@DefinitionPrefix(DaemonDefinition.PREFIX)
public final class DaemonDefinition extends AbstractDefinition<DaemonDefinition> {
	public static final String PREFIX = "Dmn";

	private final int periodInSeconds;
	private final Supplier<Daemon> daemonSupplier;
	private final boolean analytics;

	/**
	 * @param name the name starts with {@link #PREFIX}, then an uppercase letter, as in DmnPurgeTempFile
	 * @param daemonSupplier with analytics, the node calls it at each run. Without analytics, the node calls it only once.
	 * @param periodInSeconds the delay between the end of a run and the start of the next run, greater than 0
	 * @param analytics when true, the {@link io.vertigo.core.analytics.AnalyticsManager} traces each run
	 */
	public DaemonDefinition(final String name, final Supplier<Daemon> daemonSupplier, final int periodInSeconds, final boolean analytics) {
		super(name);
		//---
		Assertion.check()
				.isNotNull(daemonSupplier)
				.isTrue(periodInSeconds > 0, "period {0} must be > 0", periodInSeconds);
		//---
		this.daemonSupplier = daemonSupplier;
		this.periodInSeconds = periodInSeconds;
		this.analytics = analytics;
	}

	/**
	 * Same as the main constructor, with analytics on.
	 */
	public DaemonDefinition(final String name, final Supplier<Daemon> daemonSupplier, final int periodInSeconds) {
		this(name, daemonSupplier, periodInSeconds, true);
	}

	public int getPeriodInSeconds() {
		return periodInSeconds;
	}

	public Supplier<Daemon> getDaemonSupplier() {
		return daemonSupplier;
	}

	public boolean isAnalytics() {
		return analytics;
	}
}
