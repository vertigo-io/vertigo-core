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

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes a daemon from a public method of a component.
 * - the method takes no argument
 * - the node registers a daemon definition for the method during the boot
 *
 * @author mlaroche
 */
@Target({ ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
public @interface DaemonScheduled {

	/**
	 * The name must start with Dmn, then an uppercase letter, as in DmnPurgeTempFile.
	 * Two daemons cannot have the same name.
	 */
	String name();

	/**
	 * The delay between the end of a run and the start of the next run.
	 * The first run starts one period after the end of the boot.
	 * The period must be greater than 0.
	 */
	int periodInSeconds();

	/**
	 * When true, the {@link io.vertigo.core.analytics.AnalyticsManager} traces each run in the category daemon.
	 */
	boolean analytics() default true;
}
