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
package io.vertigo.core.plugins.analytics.log;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import jakarta.inject.Inject;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AppenderLoggingException;
import org.apache.logging.log4j.core.appender.SocketAppender;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.DefaultConfiguration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.layout.SerializedLayout;
import org.apache.logging.log4j.core.net.SocketOptions;
import org.apache.logging.log4j.layout.template.json.JsonTemplateLayout;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import io.vertigo.core.analytics.health.HealthCheck;
import io.vertigo.core.analytics.metric.Metric;
import io.vertigo.core.analytics.trace.TraceSpan;
import io.vertigo.core.impl.analytics.AnalyticsConnectorPlugin;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.NamedThreadFactory;
import io.vertigo.core.lang.json.CoreJsonAdapters;
import io.vertigo.core.node.Node;
import io.vertigo.core.node.component.Activeable;
import io.vertigo.core.param.Param;
import io.vertigo.core.param.ParamManager;
import io.vertigo.core.param.ParamValue;
import io.vertigo.core.plugins.analytics.log.log4j.AnalyticsSocketAppender;
import io.vertigo.core.plugins.analytics.log.log4j.AnalyticsSocketAppender.Builder;

/**
 * Sends the spans, the metrics and the health checks in batches to an analytics server, with a log4j socket appender.
 * - add() puts the item in a queue of at most 10,000 items
 * - when the queue is full, add() drops the item
 * - a task polls the queue every second
 * - a batch goes when it has batchSize items, or after 10 seconds
 * - each message is a JSON object with appName, host, and event for one item or events for more items
 * - without hostNameParam, the plugin uses the dev config: an IllegalStateException at start only logs
 * - with hostNameParam, an IllegalStateException at start goes to the caller
 * - with hostNameParam, the appender tries to connect again every 10 seconds
 * - stop() sends the items that wait, then stops the appender
 *
 * @author mlaroche, pchretien, npiedeloup
 */
public final class SocketLoggerAnalyticsConnectorPlugin implements AnalyticsConnectorPlugin, Activeable {
	private static final int TEN_SECONDS = 10 * 1000;
	private static final Logger LOGGER = LogManager.getLogger(SocketLoggerAnalyticsConnectorPlugin.class);
	private static final Gson GSON = CoreJsonAdapters.addCoreGsonConfig(new GsonBuilder(), false).create();
	private static final int DEFAULT_CONNECT_TIMEOUT = 250;// 250ms for connection to log4j server
	private static final int DEFAULT_SOCKET_TIMEOUT = 5000;// 5s for socket to log4j server
	private static final int DEFAULT_DISCONNECT_TIMEOUT = 5000;// 5s for disconnection to log4j server
	private static final int DEFAULT_SERVER_PORT = 4563;// DefaultPort of SocketAppender 4650 for log4j and 4562 for log4j2 and 4563 for log4j2json-gz
	private static final int LEGACY_SERVER_PORT = 4562;// LegacyPort 4562 for log4j2
	private static final int SEND_QUEUE_MAX_SIZE = 10_000;// 10k elements
	private static final int JSON_TEMPLATE_MAX_STRING_LENGTH_PER_EVENT = 500 * 1024;// max 500 KB per event (multiply by batchSize for the real limit)

	private Logger socketProcessLogger;
	private Logger socketHealthLogger;
	private Logger socketMetricLogger;

	private final String appName;
	private final String nodeName;

	private final String hostName;
	private final int port;
	private SocketAppender appender;
	private final boolean devConfig;
	private final int bufferSize;
	private final int batchSize;
	private final boolean jsonLayout;
	private final boolean compressOutputStream;

	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("v-socketLoggerAnalytics-"));

	private final AtomicInteger logSendCount = new AtomicInteger(0);
	private final AtomicInteger logErrorCount = new AtomicInteger(0);
	private volatile long logErrorEvery10sTime = 0;
	//private final ConcurrentLinkedQueue<Object> sendQueue = new ConcurrentLinkedQueue<>();
	private final Queue<Object> sendQueue = new LinkedBlockingQueue<>(SEND_QUEUE_MAX_SIZE + 1);

	/**
	 * A value has two forms: the param xxx gives the value, and the param xxxParam gives the name of a param of the ParamManager.
	 * The two forms of the same value are exclusive.
	 *
	 * @param hostNameOpt analytica.part.klee.lan.net by default
	 * @param portOpt 4563 by default. Without the JSON layout, the port must not be 4563 or 30563. The port 4562 or 30562 refuses the JSON layout and the gzip.
	 * @param nodeNameParamOpt the name of the param that gives the host of each message. The local host name is the default.
	 * @param envNameParamOpt the name of the param that gives the environment. The plugin adds it to appName, after a dash, in lower case.
	 * @param bufferSizeOpt in MB, 50 by default. The buffer keeps the data while the socket is disconnected.
	 * @param batchSizeOpt the maximum number of items in one message, 5 by default
	 * @param jsonLayoutOpt true by default. False gives the serialized layout.
	 * @param compressOutputStreamOpt gzip each write, true by default
	 */
	@Inject
	public SocketLoggerAnalyticsConnectorPlugin(
			final ParamManager paramManager,
			@ParamValue("hostName") final Optional<String> hostNameOpt,
			@ParamValue("port") final Optional<Integer> portOpt,
			@ParamValue("hostNameParam") final Optional<String> hostNameParamOpt,
			@ParamValue("portParam") final Optional<String> portParamOpt,
			@ParamValue("nodeNameParam") final Optional<String> nodeNameParamOpt,
			@ParamValue("envNameParam") final Optional<String> envNameParamOpt,
			@ParamValue("bufferSize") final Optional<Integer> bufferSizeOpt,
			@ParamValue("batchSize") final Optional<Integer> batchSizeOpt,
			@ParamValue("jsonLayout") final Optional<Boolean> jsonLayoutOpt,
			@ParamValue("jsonLayoutParam") final Optional<String> jsonLayoutParamOpt,
			@ParamValue("compressOutputStream") final Optional<Boolean> compressOutputStreamOpt,
			@ParamValue("compressOutputStreamParam") final Optional<String> compressOutputStreamParamOpt) {
		Assertion.check()
				.isNotNull(hostNameOpt)
				.isNotNull(portOpt)
				.isNotNull(hostNameParamOpt)
				.isNotNull(portParamOpt)
				.isNotNull(nodeNameParamOpt)
				.isNotNull(envNameParamOpt)
				.isNotNull(jsonLayoutParamOpt)
				.isNotNull(jsonLayoutOpt)
				.isNotNull(compressOutputStreamOpt)
				.isNotNull(compressOutputStreamParamOpt)
				.when(hostNameParamOpt.isPresent(), () -> Assertion.check().isTrue(hostNameOpt.isEmpty(), "hostName and hostNameParam are exclusive"))
				.when(portParamOpt.isPresent(), () -> Assertion.check().isTrue(portOpt.isEmpty(), "port and portParam are exclusive"))
				.when(jsonLayoutParamOpt.isPresent(), () -> Assertion.check().isTrue(jsonLayoutOpt.isEmpty(), "jsonLayout and jsonLayoutParam are exclusive"))
				.when(compressOutputStreamParamOpt.isPresent(), () -> Assertion.check().isTrue(compressOutputStreamOpt.isEmpty(), "compressOutputStream and compressOutputStreamParam are exclusive"));

		// ---
		appName = Node.getNode().getNodeConfig().appName() + envNameParamOpt.map(paramManager::getParam).map(Param::getValueAsString).map(env -> '-' + env.toLowerCase()).orElse("");
		hostName = hostNameOpt.orElseGet(() -> hostNameParamOpt.map(paramManager::getParam).map(Param::getValueAsString).orElse("analytica.part.klee.lan.net"));
		devConfig = hostNameParamOpt.isEmpty();
		port = portOpt.orElseGet(() -> portParamOpt.map(paramManager::getParam).map(Param::getValueAsInt).orElse(DEFAULT_SERVER_PORT));
		nodeName = nodeNameParamOpt
				.map(paramName -> paramManager.getOptionalParam(paramName).map(Param::getValueAsString).orElseGet(SocketLoggerAnalyticsConnectorPlugin::retrieveHostName))
				.orElseGet(SocketLoggerAnalyticsConnectorPlugin::retrieveHostName);
		bufferSize = bufferSizeOpt.orElse(50);
		batchSize = batchSizeOpt.orElse(5);
		jsonLayout = jsonLayoutOpt.orElseGet(() -> jsonLayoutParamOpt.map(paramManager::getParam).map(Param::getValueAsBoolean).orElse(true));
		compressOutputStream = compressOutputStreamOpt.orElseGet(() -> compressOutputStreamParamOpt.map(paramManager::getParam).map(Param::getValueAsBoolean).orElse(true));
		Assertion.check()
				.when(!jsonLayout, () -> Assertion.check().isTrue(port != DEFAULT_SERVER_PORT && port != DEFAULT_SERVER_PORT + 26000, "default port " + DEFAULT_SERVER_PORT + " (or " + (DEFAULT_SERVER_PORT + 26000) + ") doesn't support serialized logs, change port (may use " + DEFAULT_SERVER_PORT + ")"))
				.when(port == LEGACY_SERVER_PORT || port == LEGACY_SERVER_PORT + 26000, () -> Assertion.check().isTrue(!jsonLayout && !compressOutputStream, "legacy port " + LEGACY_SERVER_PORT + " (or " + (LEGACY_SERVER_PORT + 26000) + ") doesn't support json nor compressed logs, change port (may use " + DEFAULT_SERVER_PORT + ")"));
	}

	@Override
	public void add(final TraceSpan span) {
		Assertion.check()
				.isNotNull(span);
		//---
		if (!sendQueueFull()) {
			sendQueue.add(span);
		}
	}

	@Override
	public void add(final Metric metric) {
		Assertion.check()
				.isNotNull(metric);
		//---
		if (!sendQueueFull()) {
			sendQueue.add(metric);
		}
	}

	private boolean sendQueueFull() {
		final boolean isFull = sendQueue.size() >= SEND_QUEUE_MAX_SIZE;
		final long timeSincePreviousLog = System.currentTimeMillis() - logErrorEvery10sTime;
		if (isFull) {
			logErrorCount.addAndGet(1);
			if (timeSincePreviousLog > TEN_SECONDS) {
				LOGGER.warn("sendQueue full (" + SEND_QUEUE_MAX_SIZE + "), loose " + logErrorCount + " events (in:" + (logSendCount.get() + logErrorCount.get()) / (timeSincePreviousLog / 1000) + "/s ; out:" + logSendCount.get() / (timeSincePreviousLog / 1000) + "/s)");
				logErrorCount.set(0);
				logSendCount.set(0);
				logErrorEvery10sTime = System.currentTimeMillis();
			}
		} else if (logErrorCount.get() > 0 && timeSincePreviousLog > TEN_SECONDS * 2) {
			LOGGER.warn("sendQueue full (" + SEND_QUEUE_MAX_SIZE + "), loose " + logErrorCount + " events (in:" + (logSendCount.get() + logErrorCount.get()) / (timeSincePreviousLog / 1000) + "/s ; out:" + logSendCount.get() / (timeSincePreviousLog / 1000) + "/s)");
			logErrorCount.set(0);
			logSendCount.set(0);
			logErrorEvery10sTime = System.currentTimeMillis();
		}
		return isFull;
	}

	@Override
	public void add(final HealthCheck healthCheck) {
		Assertion.check()
				.isNotNull(healthCheck);
		//---
		if (!sendQueueFull()) {
			sendQueue.add(healthCheck);
		}
	}

	private static String retrieveHostName() {
		try {
			return InetAddress.getLocalHost().getHostName();
		} catch (final UnknownHostException e) {
			LogManager.getRootLogger().info("Cannot retrieve hostname", e);
			return "UnknownHost";
		}
	}

	@Override
	public void start() {
		final Builder appenderBuilder = AnalyticsSocketAppender.newAnalyticsBuilder()
				.setName("socketAnalytics");
		if (jsonLayout) {
			appenderBuilder.setLayout(JsonTemplateLayout.newBuilder()
					.setConfiguration(new DefaultConfiguration())
					.setCharset(StandardCharsets.UTF_8)
					.setMaxStringLength(JSON_TEMPLATE_MAX_STRING_LENGTH_PER_EVENT * batchSize).build());
		} else {
			appenderBuilder.setLayout(SerializedLayout.createLayout());
		}
		appenderBuilder.setHost(hostName)
				.setPort(port)
				.setCompress(compressOutputStream)
				.setConnectTimeoutMillis(DEFAULT_CONNECT_TIMEOUT)
				.setSocketOptions(SocketOptions.newBuilder()
						.setSoTimeout(DEFAULT_SOCKET_TIMEOUT).build());

		if (devConfig) {
			appenderBuilder
					.setImmediateFail(true)
					.setImmediateFlush(true)
					.setReconnectDelayMillis(-1)// we make only one try (documentation is incorrect 0 => defaults to 30s)
					.setBufferSize(bufferSize * 1024 * 1024) // in MB, keeps the data while the socket is disconnected
			;
		} else {
			appenderBuilder
					.setImmediateFail(false)
					.setImmediateFlush(false)
					.setReconnectDelayMillis(10000) // 10s
					.setBufferSize(bufferSize * 1024 * 1024) // in MB, keeps the data while the socket is disconnected
			;
		}

		//create the appender: like a resource, stop() must close it
		try {
			appender = appenderBuilder.build();
			appender.start();
			final LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
			final Configuration config = ctx.getConfiguration();
			config.addAppender(appender);

			final PoolerTimerTask timerTask = new PoolerTimerTask(this);
			scheduler.scheduleWithFixedDelay(timerTask, 1, 1, TimeUnit.SECONDS);
		} catch (final IllegalStateException e) { //cannot connect to the analytics server
			if (devConfig) {
				LOGGER.info("Unable to connect to analytics server", e);
			} else {
				throw e;
			}
		}
	}

	@Override
	public void stop() {
		scheduler.shutdown();
		try {
			scheduler.awaitTermination(10, TimeUnit.SECONDS);
		} catch (final InterruptedException e) {
			//the plugin stops already
			// restore the interrupted state
			Thread.currentThread().interrupt();
		}
		pollQueue();
		forceSendBatch();
		if (appender != null) {
			appender.stop(DEFAULT_DISCONNECT_TIMEOUT, TimeUnit.MILLISECONDS);
		}
		appender = null;
	}

	private Logger createLogger(final String loggerName) {
		Assertion.check()
				.isNotNull(appender, "SocketLogger is not started, cannot create logger and send analytics data. Wait until node is started.");
		// create the logger with the socket appender

		final LoggerContext context = (LoggerContext) LogManager.getContext(false); //do not close: it would stop the context
		final Configuration config = context.getConfiguration();
		final LoggerConfig loggerConfig = LoggerConfig.createLogger(false, Level.INFO, loggerName, "true", new AppenderRef[] {}, null, config, null);

		loggerConfig.addAppender(appender, null, null);
		config.addLogger(loggerName, loggerConfig);
		context.updateLoggers();
		return LogManager.getLogger(loggerName);
	}

	/**
	 * Moves the queued items to their batches, and sends the batches that are ready.
	 * A task calls it every second, and stop() calls it one last time.
	 */
	public void pollQueue() {
		//create the loggers when the appender exists
		checkSocketProcessLogger();
		try {
			//send the batches that are ready
			checkAndSendBatchIfNeeded();

			while (!sendQueue.isEmpty()) {
				final Object head = sendQueue.peek();
				if (head != null) {
					if (head instanceof TraceSpan traceSpan) {
						spanBatch.add(traceSpan);
					} else if (head instanceof Metric metric) {
						metricBatch.add(metric);
					} else if (head instanceof HealthCheck healthCheck) {
						healthCheckBatch.add(healthCheck);
					}
					sendQueue.remove(head);
					logSendCount.addAndGet(1);
				}
				//send the batches that are ready
				checkAndSendBatchIfNeeded();
			}
		} catch (final Exception e) {
			LOGGER.error("Can't send data to analytics server (sendQueueSize:" + sendQueue.size() + ")", e);
			//stop and wait for the next run
		}
	}

	private long spanBatchSend = 0;
	private final List<TraceSpan> spanBatch = new ArrayList<>();
	private long metricBatchSend = 0;
	private final List<Metric> metricBatch = new ArrayList<>();
	private long healthCheckBatchSend = 0;
	private final List<HealthCheck> healthCheckBatch = new ArrayList<>();

	private void checkSocketProcessLogger() {
		if (appender != null) {
			if (socketProcessLogger == null) {
				socketProcessLogger = createLogger("vertigo-analytics-process");
			}
			if (socketMetricLogger == null) {
				socketMetricLogger = createLogger("vertigo-analytics-metric");
			}
			if (socketHealthLogger == null) {
				socketHealthLogger = createLogger("vertigo-analytics-health");
			}
		}
	}

	private void checkAndSendBatchIfNeeded() {
		checkAndSendBatchIfNeeded(spanBatch, spanBatchSend, (time) -> spanBatchSend = time, socketProcessLogger);
		checkAndSendBatchIfNeeded(metricBatch, metricBatchSend, (time) -> metricBatchSend = time, socketMetricLogger);
		checkAndSendBatchIfNeeded(healthCheckBatch, healthCheckBatchSend, (time) -> healthCheckBatchSend = time, socketHealthLogger);
	}

	// trap: when batchSize > 1, a batch of one item restarts its timer at each check, so it waits for a second item or for stop()
	private void checkAndSendBatchIfNeeded(final List<?> items, final long batchTime, final Consumer<Long> batchTimeSetter, final Logger logger) {
		if (!items.isEmpty()) {
			if (batchSize > 1 && items.size() == 1) {
				batchTimeSetter.accept(System.currentTimeMillis());
			} else if (items.size() >= batchSize || System.currentTimeMillis() - batchTime > TEN_SECONDS) {
				sendObjects(items, logger);
				items.clear();
			}
		}
	}

	private void forceSendBatch() {
		sendObjects(spanBatch, socketProcessLogger);
		sendObjects(metricBatch, socketMetricLogger);
		sendObjects(healthCheckBatch, socketHealthLogger);
	}

	private void sendObjects(final List<?> list, final Logger logger) {
		if (appender != null && logger.isInfoEnabled() && !list.isEmpty()) {
			final JsonObject log = new JsonObject();
			log.addProperty("appName", appName);
			log.addProperty("host", nodeName);
			if (list.size() == 1) {
				log.add("event", GSON.toJsonTree(list.get(0)));
			} else {
				log.add("events", GSON.toJsonTree(list));
			}
			final String jsonEvent = GSON.toJson(log);
			try {
				logger.info(jsonEvent);
				LOGGER.trace(jsonEvent);
			} catch (final AppenderLoggingException e) {
				LOGGER.warn("Analytics send failed ({}): {}", logger.getName(), e.getMessage());
			}
		} else if (!list.isEmpty()) {
			LOGGER.warn("Inactive logger " + logger.getName());
		}
	}

	/**
	 * Calls pollQueue and logs each error, so that the scheduler does not stop the task.
	 *
	 * @author npiedeloup
	 */
	static final class PoolerTimerTask implements Runnable {
		private static final Logger LOG = LogManager.getLogger(PoolerTimerTask.class);

		private final SocketLoggerAnalyticsConnectorPlugin socketLoggerAnalyticsConnectorPlugin;

		PoolerTimerTask(final SocketLoggerAnalyticsConnectorPlugin socketLoggerAnalyticsConnectorPlugin) {
			Assertion.check()
					.isNotNull(socketLoggerAnalyticsConnectorPlugin);
			//---
			this.socketLoggerAnalyticsConnectorPlugin = socketLoggerAnalyticsConnectorPlugin;
		}

		@Override
		public void run() {
			try {//an exception would cancel the next runs of the scheduler
				socketLoggerAnalyticsConnectorPlugin.pollQueue();
			} catch (final Throwable th) { //catch Throwable, so that the task never stops in silence
				LOG.error("Can't pollQueue", th);
			}
		}
	}

}
