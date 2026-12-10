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

import java.util.List;

import io.vertigo.core.node.component.Manager;

/**
 * Schedules the daemons of the node.
 * - each daemon definition starts its schedule at the end of the boot
 * - the first run of a daemon starts one period after its schedule starts
 *
 * @author mlaroche, pchretien, npiedeloup
 */
public interface DaemonManager extends Manager {
	/**
	 * Gives one stat for each scheduled daemon.
	 * Each stat is a copy: later runs do not change it.
	 */
	List<DaemonStat> getStats();
}
