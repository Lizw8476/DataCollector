package com.streamsets.datacollector.event.handler.remote;

import com.codahale.metrics.MetricRegistry;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Splitter;
import com.google.common.base.Stopwatch;
import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.dto.PipelineConfigAndRules;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.event.binding.MessagingJsonToFromDto;
import com.streamsets.datacollector.event.client.api.EventClient;
import com.streamsets.datacollector.event.client.api.EventException;
import com.streamsets.datacollector.event.client.impl.EventClientImpl;
import com.streamsets.datacollector.event.dto.AckEvent;
import com.streamsets.datacollector.event.dto.AckEventStatus;
import com.streamsets.datacollector.event.dto.BlobDeleteEvent;
import com.streamsets.datacollector.event.dto.BlobDeleteVersionEvent;
import com.streamsets.datacollector.event.dto.BlobStoreEvent;
import com.streamsets.datacollector.event.dto.ClientEvent;
import com.streamsets.datacollector.event.dto.DisconnectedSsoCredentialsEvent;
import com.streamsets.datacollector.event.dto.Event;
import com.streamsets.datacollector.event.dto.EventType;
import com.streamsets.datacollector.event.dto.PingFrequencyAdjustmentEvent;
import com.streamsets.datacollector.event.dto.PipelineBaseEvent;
import com.streamsets.datacollector.event.dto.PipelinePreviewEvent;
import com.streamsets.datacollector.event.dto.PipelineSaveEvent;
import com.streamsets.datacollector.event.dto.PipelineSaveRulesEvent;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.event.dto.PipelineStatusEvent;
import com.streamsets.datacollector.event.dto.PipelineStatusEvents;
import com.streamsets.datacollector.event.dto.PipelineStopAndDeleteEvent;
import com.streamsets.datacollector.event.dto.SDCBuildInfo;
import com.streamsets.datacollector.event.dto.SDCInfoEvent;
import com.streamsets.datacollector.event.dto.SDCProcessMetricsEvent;
import com.streamsets.datacollector.event.dto.SaveConfigurationEvent;
import com.streamsets.datacollector.event.dto.ServerEvent;
import com.streamsets.datacollector.event.dto.StageInfo;
import com.streamsets.datacollector.event.dto.SyncAclEvent;
import com.streamsets.datacollector.event.dto.UpdateRuntimeInfoEvent;
import com.streamsets.datacollector.event.handler.DataCollector;
import com.streamsets.datacollector.event.handler.EventHandlerTask;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.event.json.SDCMetricsJson;
import com.streamsets.datacollector.event.json.ServerEventJson;
import com.streamsets.datacollector.execution.MeteringParameters;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.StartPipelineContextBuilder;
import com.streamsets.datacollector.execution.metering.MeteringParametersImpl;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.*;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.runner.production.SourceOffsetUpgrader;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.DisconnectedSecurityUtils;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.sun.java.accessibility.util.EventID;
import com.sun.management.OperatingSystemMXBean;
import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RemoteEventHandlerTask extends AbstractTask implements EventHandlerTask {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteEventHandlerTask.class);
   private static final long DEFAULT_PING_FREQUENCY = 5000L;
   private static final long SYSTEM_LIMIT_MIN_PING_FREQUENCY = 5000L;
   private static final long DEFAULT_STATUS_EVENTS_INTERVAL = 60000L;
   private static final long DEFAULT_PIPELINE_METRICS_INTERVAL = -1L;
   private static final long SYSTEM_LIMIT_MIN_STATUS_EVENTS_INTERVAL = 30000L;
   private static final String REMOTE_CONTROL = "dpm.remote.control.";
   private static final long DEFAULT_PREVIEW_TIMEOUT = 10000L;
   public static final String REMOTE_JOB_LABELS = "dpm.remote.control.job.labels";
   private static final String REMOTE_URL_PING_INTERVAL = "dpm.remote.control.ping.frequency";
   private static final String REMOTE_URL_SEND_ALL_STATUS_EVENTS_INTERVAL = "dpm.remote.control.status.events.interval";
   private static final String REMOTE_URL_SEND_ALL_PIPELINE_METRICS_INTERVAL_MILLIS = "dpm.remote.control.pipeline.metrics.interval.millis";
   private static final String DEFAULT_REMOTE_JOB_LABELS = "all";
   private static final String REMOTE_CONTROL_EVENTS_RECIPIENT = "dpm.remote.control.events.recipient";
   private static final String DEFAULT_REMOTE_CONTROL_EVENTS_RECIPIENT = "jobrunner-app";
   private static final String REMOTE_CONTROL_PROCESS_EVENTS_RECIPIENTS = "dpm.remote.control.process.events.recipients";
   private static final String REMOTE_URL_SYNC_EVENTS_PING_FREQUENCY = "dpm.remote.control.sync.events.ping.frequency";
   private static final String REMOTE_URL_HEARTBEAT_FREQUENCY = "dpm.remote.control.heartbeat.ping.frequency";
   private static final int DEFAULT_REMOTE_URL_HEARTBEAT_FREQUENCY = 60000;
   private static final int DEFAULT_REMOTE_URL_SYNC_EVENTS_PING_FREQUENCY = 5000;
   private static final String DEFAULT_REMOTE_CONTROL_PROCESS_EVENTS_RECIPIENTS = "jobrunner-app,timeseries-app";
   private static final String TIMESERIES_APP = "timeseries-app";
   public static final String REMOTE_URL_UPDATE_RUNTIME_INFO_AVAILABLE = "dpm.runtime.info.available";
   public static final boolean REMOTE_URL_UPDATE_RUNTIME_INFO_AVAILABLE_DEFAULT = false;
   private static final String METERING_ACTIVE = "metering.isActive";
   private static final boolean METERING_ACTIVE_DEFAULT = false;
   private static final String REMOTE_URL_PIPELINE_STATUSES_ENDPOINT = "jobrunner/rest/v1/job/pipelineStatusEvents";
   private static final String REMOTE_URL_PIPELINE_STATUS_ENDPOINT = "jobrunner/rest/v1/job/pipelineStatusEvent";
   private static final String REMOTE_URL_UPDATE_RUNTIME_INFO = "jobrunner/rest/v1/job/updateRuntimeInfo";
   private static final String REMOTE_URL_SDC_PROCESS_METRICS_ENDPOINT = "jobrunner/rest/v1/sdc/processMetrics";
   private static final String REMOTE_URL_SDC_HEARTBEAT_ENDPOINT = "jobrunner/rest/v1/sdc/updateLastModifiedTime";
   public static final String OFFSET = "offset";
   public static final int OFFSET_PROTOCOL_VERSION = 2;
   private static final String DPM_JOB_ID = "dpm.job.id";
   private static final String JOB_ID = "JOB_ID";
   private final DataCollector remoteDataCollector;
   private final MessagingJsonToFromDto jsonToFromDto;
   private final SafeScheduledExecutorService executorService;
   private final SafeScheduledExecutorService syncEventsExecutorService;
   private final StageLibraryTask stageLibrary;
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final List appDestinationList;
   private final List processAppDestinationList;
   private final List labelList;
   private final Map requestHeader;
   private final long defaultPingFrequency;
   private final long pipelineStatusSyncEventsSendFrequency;
   private final long heartbeatSendFrequency;
   private final Stopwatch stopWatch;
   private final Stopwatch stopWatchForSyncEvents;
   private final long sendAllStatusEventsInterval;
   private final DataStore dataStore;
   private final long sendAllPipelineMetricsInterval;
   private String jobRunnerMetricsUrl;
   private String messagingEventsUrl;
   private Configuration conf;
   private final int attempts;
   private String jobRunnerPipelineStatusEventsUrl;
   private String jobRunnerPipelineStatusEventUrl;
   private String jobRunnerUpdateRuntimeInfoUrl;
   private String jobRunnerSdcProcessMetricsEventUrl;
   private String jobRunnerSdcHeartBeatUrl;
   private boolean shouldSendSyncEvents;
   private boolean runtimeInfoEndpointAvailable;
   private int percentOfWaitIntervalBeforeSkip;
   public static final String SHOULD_SEND_SYNC_EVENTS = "dpm.should.send.sync.events";
   private static final boolean SHOULD_SEND_SYNC_EVENTS_DEFAULT = false;
   public static final String PERCENT_OF_WAIT_INTERVAL_BEFORE_SKIP = "dpm.percent.wait.interval.before.skip";
   public static final int DEFAULT_PERCENT_OF_WAIT_INTERVAL_BEFORE_SKIP = 70;
   private WebSocketToRestDispatcher webSocketToRestDispatcher;

   public RemoteEventHandlerTask(DataCollector remoteDataCollector, SafeScheduledExecutorService executorService, SafeScheduledExecutorService syncEventsExecutorService, SafeScheduledExecutorService webSocketToRestDispatcherExecutorService, StageLibraryTask stageLibrary, BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration conf) {
      this(remoteDataCollector, executorService, syncEventsExecutorService, webSocketToRestDispatcherExecutorService, stageLibrary, buildInfo, runtimeInfo, conf, null);
   }

   public RemoteEventHandlerTask(DataCollector remoteDataCollector, SafeScheduledExecutorService executorService, SafeScheduledExecutorService syncEventsExecutorService, SafeScheduledExecutorService webSocketToRestDispatcherExecutorService, StageLibraryTask stageLibrary, BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration conf, DataStore disconnectedSsoCredentialsDataStore) {
      super("REMOTE_EVENT_HANDLER");
      this.remoteDataCollector = remoteDataCollector;
      this.jsonToFromDto = MessagingJsonToFromDto.INSTANCE;
      this.executorService = executorService;
      this.syncEventsExecutorService = syncEventsExecutorService;
      this.stageLibrary = stageLibrary;
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.conf = conf;
      this.attempts = conf.get("pipeline.metrics.attempts", 0);
      this.appDestinationList = Arrays.asList(conf.get("dpm.remote.control.events.recipient", "jobrunner-app"));
      String processAppsDest = conf.get("dpm.remote.control.process.events.recipients", "jobrunner-app,timeseries-app");
      this.processAppDestinationList = Lists.newArrayList(Splitter.on(",").omitEmptyStrings().split(processAppsDest));
      String labels = conf.get("dpm.remote.control.job.labels", "all");
      this.labelList = Lists.newArrayList(Splitter.on(",").omitEmptyStrings().split(labels));
      this.defaultPingFrequency = Math.max(conf.get("dpm.remote.control.ping.frequency", 5000L), 5000L);
      this.pipelineStatusSyncEventsSendFrequency = Math.max((long)conf.get("dpm.remote.control.sync.events.ping.frequency", 5000), 5000L);
      this.heartbeatSendFrequency = Math.max((long)conf.get("dpm.remote.control.heartbeat.ping.frequency", 60000), 5000L);
      this.sendAllStatusEventsInterval = Math.max(conf.get("dpm.remote.control.status.events.interval", 60000L), 30000L);
      this.sendAllPipelineMetricsInterval = conf.get("dpm.remote.control.pipeline.metrics.interval.millis", -1L);
      this.percentOfWaitIntervalBeforeSkip = conf.get("dpm.percent.wait.interval.before.skip", 70);
      this.requestHeader = new HashMap();
      this.requestHeader.put("X-Requested-By", "SDC");
      PipelineBeanCreator.prepareForConnections(conf, runtimeInfo);
      this.stopWatch = Stopwatch.createUnstarted();
      this.stopWatchForSyncEvents = Stopwatch.createUnstarted();
      File storeFile = new File(runtimeInfo.getDataDir(), "disconnected-sso-credentials.json");
      if (disconnectedSsoCredentialsDataStore != null) {
         this.dataStore = disconnectedSsoCredentialsDataStore;
      } else {
         this.dataStore = new DataStore(storeFile);

         try {
            this.dataStore.exists();
         } catch (IOException var16) {
            LOG.warn("Could not recover disconnected credentials file '{}': {}", new Object[]{this.dataStore.getFile(), var16.toString(), var16});

            try {
               this.dataStore.delete();
            } catch (IOException var15) {
               throw new RuntimeException(Utils.format("Could not clear invalid disconected credentials file '{}': {}", new Object[]{this.dataStore.getFile(), var16.toString()}), var16);
            }
         }
      }

      this.jobRunnerMetricsUrl = "jobrunner/rest/v1/jobs/metrics";
      this.messagingEventsUrl = "messaging/rest/v1/events";
      this.jobRunnerPipelineStatusEventsUrl = "jobrunner/rest/v1/job/pipelineStatusEvents";
      this.jobRunnerPipelineStatusEventUrl = "jobrunner/rest/v1/job/pipelineStatusEvent";
      this.jobRunnerUpdateRuntimeInfoUrl = "jobrunner/rest/v1/job/updateRuntimeInfo";
      this.jobRunnerSdcProcessMetricsEventUrl = "jobrunner/rest/v1/sdc/processMetrics";
      this.jobRunnerSdcHeartBeatUrl = "jobrunner/rest/v1/sdc/updateLastModifiedTime";
      this.webSocketToRestDispatcher = new WebSocketToRestDispatcher(conf, runtimeInfo, webSocketToRestDispatcherExecutorService);
   }

   @VisibleForTesting
   DataStore getDisconnectedSsoCredentialsDataStore() {
      return this.dataStore;
   }

   @VisibleForTesting
   String getJobRunnerPipelineStatusEventsUrl() {
      return this.jobRunnerPipelineStatusEventsUrl;
   }

   @VisibleForTesting
   String getJobRunnerPipelineStatusEventUrl() {
      return this.jobRunnerPipelineStatusEventUrl;
   }

   @VisibleForTesting
   String getSdcProcessMetricsEventUrl() {
      return this.jobRunnerSdcProcessMetricsEventUrl;
   }

   @VisibleForTesting
   void delayedInitTask() {
      this.shouldSendSyncEvents = this.conf.get("dpm.should.send.sync.events", false);
      this.runtimeInfoEndpointAvailable = this.conf.get("dpm.runtime.info.available", false);
      LOG.info("Will send sync events: {}", this.shouldSendSyncEvents);
      LOG.info("Will send runtime info events: {}", this.runtimeInfoEndpointAvailable);
      this.remoteDataCollector.init();
   }

   public void runTask() {
      this.delayedInitTask();
      this.executorService.schedule(this.createEventHandlerCallable(this.getStartupReportEvent()), 10000L, TimeUnit.MILLISECONDS);
      if (this.shouldSendSyncEvents) {
         HeartbeatSender heartbeatSender = new HeartbeatSender(new EventClientImpl(this.conf, () -> {
            return (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
         }));
         this.syncEventsExecutorService.scheduleAtFixedRate(heartbeatSender, 10000L, this.heartbeatSendFrequency, TimeUnit.MILLISECONDS);
         this.syncEventsExecutorService.schedule(new SyncEventSender(new EventClientImpl(this.conf, () -> {
            return (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
         }), this.remoteDataCollector, this.jsonToFromDto, this.sendAllStatusEventsInterval, this.runtimeInfo, this.syncEventsExecutorService, this.stopWatchForSyncEvents, this.pipelineStatusSyncEventsSendFrequency, this.percentOfWaitIntervalBeforeSkip), 5000L, TimeUnit.MILLISECONDS);
      }

      this.webSocketToRestDispatcher.runTask();
   }

   @VisibleForTesting
   EventHandlerCallable createEventHandlerCallable(ClientEvent startupEvent) {
      return new EventHandlerCallable(this.remoteDataCollector, new EventClientImpl(this.conf, () -> {
         return (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
      }), this.jsonToFromDto, new ArrayList(), new ArrayList(), startupEvent, this.executorService, this.defaultPingFrequency, this.appDestinationList, this.processAppDestinationList, this.requestHeader, this.stopWatch, this.sendAllStatusEventsInterval, this.sendAllPipelineMetricsInterval, new LinkedHashMap(), this.runtimeInfo);
   }

   @VisibleForTesting
   ClientEvent getStartupReportEvent() {
      List stageInfoList = new ArrayList();
      Iterator var2 = this.stageLibrary.getStages().iterator();

      while(var2.hasNext()) {
         StageDefinition stageDef = (StageDefinition)var2.next();
         stageInfoList.add(new StageInfo(stageDef.getName(), stageDef.getVersion(), stageDef.getLibrary()));
      }

      Runtime runtime = Runtime.getRuntime();
      SDCInfoEvent sdcInfoEvent = new SDCInfoEvent(this.runtimeInfo.getId(), this.runtimeInfo.getBaseHttpUrl(false), System.getProperty("java.runtime.version"), stageInfoList, new SDCBuildInfo(this.buildInfo.getVersion(), this.buildInfo.getBuiltBy(), this.buildInfo.getBuiltDate(), this.buildInfo.getBuiltRepoSha(), this.buildInfo.getSourceMd5Checksum()), this.labelList, 2, Strings.emptyToNull(this.runtimeInfo.getDeploymentId()), Strings.emptyToNull(this.conf.get("dpm.remote.csp.deployment.id", null)), runtime.maxMemory());
      return new ClientEvent(UUID.randomUUID().toString(), this.appDestinationList, false, false, EventType.SDC_INFO_EVENT, sdcInfoEvent, null);
   }

   public void stopTask() {
      if (this.shouldSendSyncEvents) {
         EventClient eventClient = new EventClientImpl(this.conf, () -> {
            return (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
         });
         if (this.runtimeInfoEndpointAvailable) {
            try {
               Iterator var2 = this.remoteDataCollector.getUpdateRuntimeInfoEvents().iterator();

               while(var2.hasNext()) {
                  UpdateRuntimeInfoEvent runtimeInfoEvent = (UpdateRuntimeInfoEvent)var2.next();
                  eventClient.sendSyncEvents(this.jobRunnerUpdateRuntimeInfoUrl, new HashMap(), this.requestHeader, runtimeInfoEvent, 1L);
               }
            } catch (Exception var6) {
               LOG.error("Cannot send pipeline runtime info events in shutdown hook: {}", var6, var6);
            }
         }

         List pipelineStatusEventList = new ArrayList();

         try {
            Iterator var8 = this.remoteDataCollector.getPipelines().iterator();

            while(var8.hasNext()) {
               PipelineAndValidationStatus pipelineAndValidationStatus = (PipelineAndValidationStatus)var8.next();
               pipelineStatusEventList.add(createPipelineStatusEvent(this.jsonToFromDto, pipelineAndValidationStatus));
            }

            PipelineStatusEvents pipelineStatusEvents = new PipelineStatusEvents();
            pipelineStatusEvents.setPipelineStatusEventList(pipelineStatusEventList);
            LOG.info("Sending status of all pipelines one last time in shutdown hook");
            eventClient.sendSyncEvents(this.jobRunnerPipelineStatusEventsUrl, new HashMap(), this.requestHeader, pipelineStatusEvents, 1L);
         } catch (Exception var5) {
            LOG.error("Cannot send pipeline status events in shutdown hook: {}", var5, var5);
         }
      } else {
         LOG.info("Doing nothing as sending events in shutdown hook is not supported as sync events is set to false");
      }

      this.webSocketToRestDispatcher.stopTask();
      this.executorService.shutdownNow();
   }

   public RemoteDataCollectorResult handleLocalEvent(Event event, EventType eventType, Map connections) {
      RemoteDataCollectorResult result;
      try {
         switch (eventType) {
            case PREVIEW_CONNECTION:
            case PREVIEW_PIPELINE:
               PipelinePreviewEvent pipelinePreviewEvent = (PipelinePreviewEvent)event;
               List<StageOutputJson> stageOutputJsons = new LinkedList();
               String stageOutputOverridesJsonText = pipelinePreviewEvent.getStageOutputsToOverrideJsonText();
               if (StringUtils.isNotBlank(stageOutputOverridesJsonText)) {
                  TypeReference<Collection<StageOutputJson>> typeRef = new TypeReference<Collection<StageOutputJson>>() {
                  };
                  stageOutputJsons.addAll(ObjectMapperFactory.get().readValue(stageOutputOverridesJsonText, typeRef));
               }

               List stageOutputs = (List)stageOutputJsons.stream().map((json) -> {
                  return json.getStageOutput();
               }).collect(Collectors.toList());
               long timeoutMillis = pipelinePreviewEvent.getTimeoutMillis() > 0L ? pipelinePreviewEvent.getTimeoutMillis() : 10000L;
               if (eventType == EventType.PREVIEW_CONNECTION) {
                  result = RemoteDataCollectorResult.immediate(this.remoteDataCollector.previewConnection(pipelinePreviewEvent.getUser(), pipelinePreviewEvent.getName(), pipelinePreviewEvent.getRev(), timeoutMillis, pipelinePreviewEvent.getInterceptorConfiguration(), pipelinePreviewEvent.getAfterActionsFunction(), connections));
               } else {
                  result = RemoteDataCollectorResult.immediate(this.remoteDataCollector.previewPipeline(pipelinePreviewEvent.getUser(), pipelinePreviewEvent.getName(), pipelinePreviewEvent.getRev(), pipelinePreviewEvent.getBatches(), pipelinePreviewEvent.getBatchSize(), pipelinePreviewEvent.isSkipTargets(), pipelinePreviewEvent.isSkipLifecycleEvents(), pipelinePreviewEvent.getStopStage(), stageOutputs, timeoutMillis, pipelinePreviewEvent.isTestOrigin(), pipelinePreviewEvent.getInterceptorConfiguration(), pipelinePreviewEvent.getAfterActionsFunction(), connections));
               }
               break;
            default:
               result = this.handleEventHelper(event, eventType, connections);
         }
      } catch (Exception var11) {
         LOG.error("Encountered exception handling local event type: '{}': {}", new Object[]{eventType, var11.getMessage(), var11});
         result = RemoteDataCollectorResult.error(Utils.format("Local event type: '{}' encountered exception '{}'", new Object[]{eventType, var11.getMessage()}));
      }

      return result;
   }

   public RemoteDataCollectorResult handleRemoteEvent(Event event, EventType eventType, Map connections) {
      RemoteDataCollectorResult result;
      try {
         result = this.handleEventHelper(event, eventType, connections);
      } catch (Exception var6) {
         LOG.error("Encountered exception handling remote event type: '{}': {}", new Object[]{eventType, var6.getMessage(), var6});
         result = RemoteDataCollectorResult.error(Utils.format("Remote event type: '{}' encountered exception '{}'", new Object[]{eventType, var6.getMessage()}));
      }

      return result;
   }

   private RemoteDataCollectorResult handleEventHelper(Event event, EventType eventType, Map connections) throws Exception {
      RemoteDataCollectorResult result = RemoteDataCollectorResult.empty();
      ScheduledExecutorService execService;
      switch (eventType) {
         case PING_FREQUENCY_ADJUSTMENT:
            result = RemoteDataCollectorResult.immediate(((PingFrequencyAdjustmentEvent)event).getPingFrequency());
            break;
         case SAVE_PIPELINE:
            PipelineSaveEvent pipelineSaveEvent = (PipelineSaveEvent)event;
            PipelineConfigAndRules pipelineConfigAndRules = pipelineSaveEvent.getPipelineConfigurationAndRules();
            TypeReference<PipelineConfigurationJson> typeRef = new TypeReference<PipelineConfigurationJson>() {
            };
            PipelineConfigurationJson pipelineConfigJson = (PipelineConfigurationJson)this.jsonToFromDto.deserialize(pipelineConfigAndRules.getPipelineConfig(), typeRef);
            RuleDefinitionsJson ruleDefinitionsJson = (RuleDefinitionsJson)this.jsonToFromDto.deserialize(pipelineConfigAndRules.getPipelineRules(), new TypeReference<RuleDefinitionsJson>() {
            });
            SourceOffset sourceOffset = getSourceOffset(pipelineSaveEvent);
            String pipelineId = this.remoteDataCollector.savePipeline(pipelineSaveEvent.getUser(), pipelineSaveEvent.getName(), pipelineSaveEvent.getRev(), pipelineSaveEvent.getDescription(), sourceOffset, BeanHelper.unwrapPipelineConfiguration(pipelineConfigJson), BeanHelper.unwrapRuleDefinitions(ruleDefinitionsJson), pipelineSaveEvent.getAcl(), new HashMap(), connections);
            result = RemoteDataCollectorResult.immediate(pipelineId);
            break;
         case SAVE_RULES_PIPELINE:
            PipelineSaveRulesEvent pipelineSaveRulesEvent = (PipelineSaveRulesEvent)event;
            ruleDefinitionsJson = (RuleDefinitionsJson)this.jsonToFromDto.deserialize(pipelineSaveRulesEvent.getRuleDefinitions(), new TypeReference<RuleDefinitionsJson>() {
            });
            this.remoteDataCollector.savePipelineRules(pipelineSaveRulesEvent.getName(), pipelineSaveRulesEvent.getRev(), BeanHelper.unwrapRuleDefinitions(ruleDefinitionsJson));
            break;
         case START_PIPELINE:
            PipelineStartEvent pipelineStartEvent = (PipelineStartEvent)event;
            boolean isMeteringActive = this.conf.get("metering.isActive", false);
            MeteringParameters meteringParameters = isMeteringActive ? new MeteringParametersImpl(pipelineStartEvent.getJobId(), pipelineStartEvent.getJobActiveId(), pipelineStartEvent.getUser(), pipelineStartEvent.getRunId()) : MeteringParameters.EMPTY;
            Runner.StartPipelineContext startPipelineContext = (new StartPipelineContextBuilder(pipelineStartEvent.getUser())).withEmail(pipelineStartEvent.getEmail()).withGroups(pipelineStartEvent.getGroups()).withInterceptorConfigurations(pipelineStartEvent.getInterceptorConfiguration()).withMeteringParameters((MeteringParameters)meteringParameters).build();
            this.remoteDataCollector.start(startPipelineContext, pipelineStartEvent);
            break;
         case STOP_PIPELINE:
            PipelineBaseEvent pipelineStopEvent = (PipelineBaseEvent)event;
            this.remoteDataCollector.stop(pipelineStopEvent.getUser(), pipelineStopEvent.getName(), pipelineStopEvent.getRev());
            break;
         case VALIDATE_PIPELINE:
            PipelineBaseEvent pipelineValidataEvent = (PipelineBaseEvent)event;
            this.remoteDataCollector.validateConfigs(pipelineValidataEvent.getUser(), pipelineValidataEvent.getName(), pipelineValidataEvent.getRev(), Collections.emptyList());
            break;
         case RESET_OFFSET_PIPELINE:
            PipelineBaseEvent pipelineResetOffsetEvent = (PipelineBaseEvent)event;
            this.remoteDataCollector.resetOffset(pipelineResetOffsetEvent.getUser(), pipelineResetOffsetEvent.getName(), pipelineResetOffsetEvent.getRev());
            break;
         case DELETE_HISTORY_PIPELINE:
            PipelineBaseEvent pipelineDeleteHistoryEvent = (PipelineBaseEvent)event;
            this.remoteDataCollector.deleteHistory(pipelineDeleteHistoryEvent.getUser(), pipelineDeleteHistoryEvent.getName(), pipelineDeleteHistoryEvent.getRev());
            break;
         case DELETE_PIPELINE:
            PipelineBaseEvent pipelineDeleteEvent = (PipelineBaseEvent)event;
            this.remoteDataCollector.delete(pipelineDeleteEvent.getName(), pipelineDeleteEvent.getRev());
            break;
         case STOP_DELETE_PIPELINE:
            PipelineStopAndDeleteEvent pipelineStopDeleteEvent = (PipelineStopAndDeleteEvent)event;
            result = RemoteDataCollectorResult.futureAck(this.remoteDataCollector.stopAndDelete(pipelineStopDeleteEvent.getUser(), pipelineStopDeleteEvent.getName(), pipelineStopDeleteEvent.getRev(), pipelineStopDeleteEvent.getForceTimeoutMillis()));
            break;
         case BLOB_STORE:
            BlobStoreEvent blobStoreEvent = (BlobStoreEvent)event;
            this.remoteDataCollector.blobStore(blobStoreEvent.getNamespace(), blobStoreEvent.getId(), blobStoreEvent.getVersion(), blobStoreEvent.getContent());
            break;
         case BLOB_DELETE:
            BlobDeleteEvent blobDeleteEvent = (BlobDeleteEvent)event;
            this.remoteDataCollector.blobDelete(blobDeleteEvent.getNamespace(), blobDeleteEvent.getId());
            break;
         case BLOB_DELETE_VERSION:
            BlobDeleteVersionEvent blobDeleteVersionEvent = (BlobDeleteVersionEvent)event;
            this.remoteDataCollector.blobDelete(blobDeleteVersionEvent.getNamespace(), blobDeleteVersionEvent.getId(), blobDeleteVersionEvent.getVersion());
            break;
         case SAVE_CONFIGURATION:
            SaveConfigurationEvent saveConfigurationEvent = (SaveConfigurationEvent)event;
            this.remoteDataCollector.storeConfiguration(saveConfigurationEvent.getConfiguration());
            break;
         case SYNC_ACL:
            this.remoteDataCollector.syncAcl(((SyncAclEvent)event).getAcl());
            break;
         case SSO_DISCONNECTED_MODE_CREDENTIALS:
            DisconnectedSecurityUtils.writeDisconnectedCredentials(this.getDisconnectedSsoCredentialsDataStore(), (DisconnectedSsoCredentialsEvent)event);
            break;
         case RESTART_ENGINE:
            execService = this.createShutdownExecutorService();
            execService.schedule(() -> {
               LOG.info("Initiating restart requested by SCH");
               this.runtimeInfo.shutdown(88);
            }, 5L, TimeUnit.SECONDS);
            execService.shutdown();
            break;
         case SHUTDOWN_ENGINE:
            execService = this.createShutdownExecutorService();
            execService.schedule(() -> {
               LOG.info("Initiating shutdown requested by SCH");
               this.runtimeInfo.shutdown(0);
            }, 5L, TimeUnit.SECONDS);
            execService.shutdown();
            break;
         default:
            result = RemoteDataCollectorResult.error(Utils.format("Unrecognized event: '{}'", new Object[]{eventType}));
      }

      return result;
   }

   @VisibleForTesting
   ScheduledExecutorService createShutdownExecutorService() {
      return new SafeScheduledExecutorService(1, "restart-engine");
   }

   private static @Nullable SourceOffset getSourceOffset(PipelineSaveEvent pipelineSaveEvent) throws IOException {
      String offset = pipelineSaveEvent.getOffset();
      SourceOffset sourceOffset;
      if (pipelineSaveEvent.getOffsetProtocolVersion() < 2) {
         sourceOffset = new SourceOffset();
         sourceOffset.setOffset(offset);
      } else if (null == offset) {
         sourceOffset = new SourceOffset(2, Collections.emptyMap());
      } else {
         SourceOffsetJson sourceOffsetJson = (SourceOffsetJson)ObjectMapperFactory.get().readValue(offset, SourceOffsetJson.class);
         sourceOffset = BeanHelper.unwrapSourceOffset(sourceOffsetJson);
      }

      new SourceOffsetUpgrader();
      SourceOffsetUpgrader.upgrade(sourceOffset);
      return sourceOffset;
   }

   private static void logWarningIfAPICallTimeExceedsThreshold(String apiName, long threshold, long startTime, long endTime) {
      long duration = endTime - startTime;
      if (duration > threshold) {
         LOG.warn("Time taken to make {} call: {} secs", apiName, duration / 1000L);
      }

   }

   static boolean hasElapsedWaitPercentInterval(Stopwatch stopWatch, long waitBetweenSendingStatusEvents, int x) {
      return (float)stopWatch.elapsed(TimeUnit.MILLISECONDS) >= (float)x / 100.0F * (float)waitBetweenSendingStatusEvents;
   }

   static PipelineStatusEvent createPipelineStatusEvent(MessagingJsonToFromDto jsonToFromDto, PipelineAndValidationStatus pipelineAndValidationStatus) throws JsonProcessingException {
      PipelineStatusEvent pipelineStatusEvent = new PipelineStatusEvent(pipelineAndValidationStatus.getName(), pipelineAndValidationStatus.getTitle(), pipelineAndValidationStatus.getRev(), pipelineAndValidationStatus.getTimeStamp(), pipelineAndValidationStatus.isRemote(), pipelineAndValidationStatus.getPipelineStatus(), pipelineAndValidationStatus.getMessage(), pipelineAndValidationStatus.getWorkerInfos(), pipelineAndValidationStatus.getValidationStatus(), jsonToFromDto.serialize(BeanHelper.wrapIssues(pipelineAndValidationStatus.getIssues())), pipelineAndValidationStatus.isClusterMode(), pipelineAndValidationStatus.getOffset(), 2, pipelineAndValidationStatus.getAcl(), pipelineAndValidationStatus.getRunnerCount());
      LOG.debug("Created pipeline status event with name and title {}::{}", pipelineAndValidationStatus.getName(), pipelineAndValidationStatus.getTitle());
      return pipelineStatusEvent;
   }

   static SDCProcessMetricsEvent getSdcMetricsEvent(RuntimeInfo runtimeInfo) {
      OperatingSystemMXBean osBean = (OperatingSystemMXBean)ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
      Runtime runtime = Runtime.getRuntime();
      SDCProcessMetricsEvent sdcProcessMetricsEvent = new SDCProcessMetricsEvent();
      sdcProcessMetricsEvent.setTimestamp(System.currentTimeMillis());
      sdcProcessMetricsEvent.setSdcId(runtimeInfo.getId());
      sdcProcessMetricsEvent.setCpuLoad(osBean.getProcessCpuLoad() * 100.0);
      sdcProcessMetricsEvent.setUsedMemory((double)(runtime.totalMemory() - runtime.freeMemory()));
      return sdcProcessMetricsEvent;
   }

   static void sendPipelineMetrics(DataCollector remoteDataCollector, EventClient eventClient, String jobRunnerUrl, Map requestHeader, long attempts) throws IOException, PipelineException {
      if (attempts != 0L) {
         ObjectMapper objectMapper = ObjectMapperFactory.get();
         List sdcMetricsJsonList = new ArrayList();
         Iterator var8 = remoteDataCollector.getRemotePipelines().iterator();

         while(var8.hasNext()) {
            PipelineState pipelineState = (PipelineState)var8.next();
            Runner runner = remoteDataCollector.getRunner(pipelineState.getPipelineId(), pipelineState.getRev());
            if (runner != null) {
               PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(runner.getPipelineConfiguration(pipelineState.getUser()), new ArrayList(), null, null, null);
               SDCMetricsJson sdcMetricsJson = new SDCMetricsJson();
               Object metrics = runner.getMetrics();
               if (metrics instanceof MetricRegistry) {
                  MetricRegistry metricRegistry = (MetricRegistry)metrics;
                  sdcMetricsJson.setMetrics((MetricRegistryJson)ObjectMapperFactory.get().readValue(objectMapper.writer().writeValueAsString(metricRegistry), MetricRegistryJson.class));
               } else if (metrics instanceof MetricRegistryJson) {
                  sdcMetricsJson.setMetrics((MetricRegistryJson)metrics);
               }

               Map metadata = new HashMap();
               metadata.put("dpm.job.id", (String)pipelineConfigBean.constants.get("JOB_ID"));
               sdcMetricsJson.setMetadata(metadata);
               sdcMetricsJsonList.add(sdcMetricsJson);
            }
         }

         if (sdcMetricsJsonList.size() != 0) {
            eventClient.submit(jobRunnerUrl, new HashMap(), requestHeader, sdcMetricsJsonList, attempts);
         }

      }
   }

   @VisibleForTesting
   class EventHandlerCallable implements Callable {
      private final DataCollector remoteDataCollector;
      private final EventClient eventClient;
      private final MessagingJsonToFromDto jsonToFromDto;
      private final SafeScheduledExecutorService executorService;
      private final Map requestHeader;
      private final List jobEventDestinationList;
      private final List processAppDestinationList;
      private final Stopwatch stopWatch;
      private final long waitBetweenSendingStatusEvents;
      private final long waitBetweenSendingPipelineMetrics;
      private List ackEventList;
      private List remoteEventList;
      private ClientEvent sdcInfoEvent;
      private long delay;
      private Map<ServerEvent, Future> eventToAckEventFuture;
      private RuntimeInfo runtimeInfo;

      public EventHandlerCallable(DataCollector remoteDataCollector, EventClient messagingEventClient, MessagingJsonToFromDto jsonToFromDto, List ackEventList, List remoteEventList, ClientEvent sdcInfoEvent, SafeScheduledExecutorService executorService, long delay, List jobEventDestinationList, List processAppDestinationList, Map requestHeader, Stopwatch stopWatch, long waitBetweenSendingStatusEvents, long waitBetweenSendingPipelineMetrics, Map eventToAckEventFuture, RuntimeInfo runtimeInfo) {
         this.remoteDataCollector = remoteDataCollector;
         this.eventClient = messagingEventClient;
         this.jsonToFromDto = jsonToFromDto;
         this.executorService = executorService;
         this.delay = delay;
         this.jobEventDestinationList = jobEventDestinationList;
         this.processAppDestinationList = processAppDestinationList;
         this.ackEventList = ackEventList;
         this.remoteEventList = remoteEventList;
         this.sdcInfoEvent = sdcInfoEvent;
         this.requestHeader = requestHeader;
         this.stopWatch = stopWatch;
         this.waitBetweenSendingStatusEvents = waitBetweenSendingStatusEvents;
         this.waitBetweenSendingPipelineMetrics = waitBetweenSendingPipelineMetrics;
         this.eventToAckEventFuture = eventToAckEventFuture;
         this.runtimeInfo = runtimeInfo;
      }

      public Void call() {
         try {
            this.callRemoteControl();
         } catch (Exception var5) {
            RemoteEventHandlerTask.LOG.warn("Cannot connect to send/receive events: {}", var5.toString());
            RemoteEventHandlerTask.LOG.trace("Entire error message", var5);
         } finally {
            this.executorService.schedule(RemoteEventHandlerTask.this.new EventHandlerCallable(this.remoteDataCollector, this.eventClient, this.jsonToFromDto, this.ackEventList, this.remoteEventList, this.sdcInfoEvent, this.executorService, this.delay, this.jobEventDestinationList, this.processAppDestinationList, this.requestHeader, this.stopWatch, this.waitBetweenSendingStatusEvents, this.waitBetweenSendingPipelineMetrics, this.eventToAckEventFuture, this.runtimeInfo), this.delay, TimeUnit.MILLISECONDS);
         }

         return null;
      }

      @VisibleForTesting
      long getDelay() {
         return this.delay;
      }

      @VisibleForTesting
      List getAckEventList() {
         return this.ackEventList;
      }

      private void sendEventsAsync(List clientEventList) {
         try {
            Iterator var3;
            PipelineAndValidationStatus pipelineAndValidationStatus;
            if (this.stopWatch.isRunning() && this.stopWatch.elapsed(TimeUnit.MILLISECONDS) <= this.waitBetweenSendingStatusEvents) {
               List pipelineAndValidationStatuses = this.remoteDataCollector.getRemotePipelinesWithChanges();
               var3 = pipelineAndValidationStatuses.iterator();

               while(var3.hasNext()) {
                  pipelineAndValidationStatus = (PipelineAndValidationStatus)var3.next();
                  PipelineStatusEvent pipelineStatusEvent = RemoteEventHandlerTask.createPipelineStatusEvent(this.jsonToFromDto, pipelineAndValidationStatus);
                  ClientEvent clientEvent = new ClientEvent(UUID.randomUUID().toString(), this.jobEventDestinationList, false, false, EventType.STATUS_PIPELINE, RemoteEventHandlerTask.createPipelineStatusEvent(this.jsonToFromDto, pipelineAndValidationStatus), null);
                  this.remoteEventList.add(clientEvent);
                  RemoteEventHandlerTask.LOG.info(Utils.format("Sending event for remote pipeline: '{}' in status: '{}'", new Object[]{pipelineStatusEvent.getName(), pipelineStatusEvent.getPipelineStatus()}));
               }
            } else {
               List pipelineStatusEventList = new ArrayList();
               RemoteEventHandlerTask.LOG.debug("Sending status of all pipelines in async fashion");
               var3 = this.remoteDataCollector.getPipelines().iterator();

               while(var3.hasNext()) {
                  pipelineAndValidationStatus = (PipelineAndValidationStatus)var3.next();
                  pipelineStatusEventList.add(RemoteEventHandlerTask.createPipelineStatusEvent(this.jsonToFromDto, pipelineAndValidationStatus));
               }

               this.stopWatch.reset();
               PipelineStatusEvents pipelineStatusEvents = new PipelineStatusEvents();
               pipelineStatusEvents.setPipelineStatusEventList(pipelineStatusEventList);
               clientEventList.add(new ClientEvent(UUID.randomUUID().toString(), this.jobEventDestinationList, false, false, EventType.STATUS_MULTIPLE_PIPELINES, pipelineStatusEvents, null));
               this.remoteEventList.clear();
               clientEventList.add(new ClientEvent(UUID.randomUUID().toString(), this.processAppDestinationList, false, false, EventType.SDC_PROCESS_METRICS_EVENT, RemoteEventHandlerTask.getSdcMetricsEvent(this.runtimeInfo), null));
            }
         } catch (Exception var7) {
            RemoteEventHandlerTask.LOG.warn(Utils.format("Error while creating/serializing pipeline status event: '{}'", new Object[]{var7}), var7);
         }

         clientEventList.addAll(this.remoteEventList);
      }

      @VisibleForTesting
      void callRemoteControl() {
         List<ClientEvent> clientEventList = new ArrayList();
         Iterator var2 = this.ackEventList.iterator();

         while(var2.hasNext()) {
            ClientEvent ackEvent = (ClientEvent)var2.next();
            clientEventList.add(ackEvent);
         }

         clientEventList.addAll(this.getQueuedAckEvents());
         if (this.sdcInfoEvent != null) {
            clientEventList.add(this.sdcInfoEvent);
         }

         if (!RemoteEventHandlerTask.this.shouldSendSyncEvents) {
            this.sendEventsAsync(clientEventList);
         } else if (!this.stopWatch.isRunning() || this.stopWatch.elapsed(TimeUnit.MILLISECONDS) > this.waitBetweenSendingStatusEvents) {
            this.stopWatch.reset();
            RemoteEventHandlerTask.LOG.debug("Sending metrics event to time-series app");
            clientEventList.add(new ClientEvent(UUID.randomUUID().toString(), Collections.singletonList("timeseries-app"), false, false, EventType.SDC_PROCESS_METRICS_EVENT, RemoteEventHandlerTask.getSdcMetricsEvent(this.runtimeInfo), null));
         }

         try {
            if (this.waitBetweenSendingPipelineMetrics != -1L && (!this.stopWatch.isRunning() || this.stopWatch.elapsed(TimeUnit.MILLISECONDS) > this.waitBetweenSendingPipelineMetrics)) {
               RemoteEventHandlerTask.sendPipelineMetrics(this.remoteDataCollector, this.eventClient, RemoteEventHandlerTask.this.jobRunnerMetricsUrl, this.requestHeader, (long)RemoteEventHandlerTask.this.attempts);
            }
         } catch (PipelineException | IOException var8) {
            RemoteEventHandlerTask.LOG.warn("Error while sending metrics to server:  " + var8, var8);
         }

         List serverEventJsonList;
         try {
            List clientEventJsonList = this.jsonToFromDto.toJson(clientEventList);
            serverEventJsonList = this.eventClient.submit(RemoteEventHandlerTask.this.messagingEventsUrl, new HashMap(), this.requestHeader, false, clientEventJsonList);
            this.remoteEventList.clear();
            if (!this.eventToAckEventFuture.isEmpty()) {
               Set<String> eventIds = (Set)clientEventList.stream().map(ClientEvent::getEventId).collect(Collectors.toSet());
               Set eventsAlreadyAcked = (Set)this.eventToAckEventFuture.keySet().stream().filter((serverEvent) -> {
                  return eventIds.contains(serverEvent.getEventId());
               }).collect(Collectors.toSet());
               RemoteEventHandlerTask.LOG.info("Removing already acked events {}", eventsAlreadyAcked);
               this.eventToAckEventFuture.keySet().removeAll(eventsAlreadyAcked);
            }

            if (!this.stopWatch.isRunning()) {
               this.stopWatch.start();
            }
         } catch (EventException | IOException var7) {
            RemoteEventHandlerTask.LOG.warn("Error while sending/receiving events to server:  " + var7, var7);
            return;
         }

         List ackClientEventList = new ArrayList();
         Iterator var12 = serverEventJsonList.iterator();

         while(var12.hasNext()) {
            ServerEventJson serverEventJson = (ServerEventJson)var12.next();
            ClientEvent clientEvent = this.handlePipelineEvent(serverEventJson);
            if (clientEvent != null) {
               ackClientEventList.add(clientEvent);
            }
         }

         this.ackEventList = ackClientEventList;
         this.sdcInfoEvent = null;
      }

      private String handleServerEvent(ServerEvent serverEvent) {
         String ackEventMessage = null;
         Event event = serverEvent.getEvent();
         EventType eventType = serverEvent.getEventType();
         RemoteEventHandlerTask.LOG.info("Handling {} event: '{}' ", eventType, serverEvent);
         RemoteDataCollectorResult result = RemoteEventHandlerTask.this.handleRemoteEvent(event, eventType, new HashMap());
         if (result.isError()) {
            RemoteEventHandlerTask.LOG.error(result.getErrorMessage());
            ackEventMessage = result.getErrorMessage();
         } else {
            if (result.getFutureAck() != null) {
               this.eventToAckEventFuture.put(serverEvent, result.getFutureAck());
            }

            if (result.getImmediateResult() != null) {
               switch (eventType) {
                  case PING_FREQUENCY_ADJUSTMENT:
                     this.delay = (Long)result.getImmediateResult();
                     break;
                  default:
                     if (RemoteEventHandlerTask.LOG.isDebugEnabled()) {
                        RemoteEventHandlerTask.LOG.debug("Immediate result from handling remote {} event: {}", eventType, result.getImmediateResult());
                     }
               }
            }
         }

         return ackEventMessage;
      }

      private List getQueuedAckEvents() {
         List clientEvents = new ArrayList();
         this.eventToAckEventFuture.entrySet().forEach((eventIdToAckEventFuture) -> {
            Future future = (Future)eventIdToAckEventFuture.getValue();
            if (future.isDone()) {
               ServerEvent serverEvent = (ServerEvent)eventIdToAckEventFuture.getKey();

               AckEvent ackEvent;
               try {
                  ackEvent = (AckEvent)future.get();
               } catch (Exception var8) {
                  String errorMsg = Utils.format("Error while trying to get an ack event for eventType {}, eventId: {}, error is {} ", new Object[]{serverEvent.getEventType(), serverEvent.getEventId(), var8});
                  RemoteEventHandlerTask.LOG.warn(errorMsg, var8);
                  ackEvent = new AckEvent(AckEventStatus.ERROR, errorMsg);
               }

               clientEvents.add(new ClientEvent(serverEvent.getEventId(), this.jobEventDestinationList, false, true, EventType.ACK_EVENT, ackEvent, null));
            }

         });
         return clientEvents;
      }

      @VisibleForTesting
      ClientEvent handlePipelineEvent(ServerEventJson serverEventJson) {
         Set eventIdSet = (Set)this.eventToAckEventFuture.keySet().stream().map(ServerEvent::getEventId).collect(Collectors.toSet());
         if (eventIdSet.contains(serverEventJson.getEventId())) {
            RemoteEventHandlerTask.LOG.debug("Not processing event {} of type {} as its already being processed", serverEventJson.getEventId(), serverEventJson.getEventTypeId());
            return null;
         } else {
            ServerEvent serverEvent = null;

            AckEventStatus ackEventStatus;
            String ackEventMessage;
            try {
               serverEvent = this.jsonToFromDto.asDto(serverEventJson);
               if (serverEvent != null) {
                  ackEventMessage = this.handleServerEvent(serverEvent);
                  if (serverEvent.getEventType() == EventType.STOP_DELETE_PIPELINE) {
                     return null;
                  }

                  ackEventStatus = ackEventMessage == null ? AckEventStatus.SUCCESS : AckEventStatus.ERROR;
               } else {
                  ackEventStatus = AckEventStatus.IGNORE;
                  ackEventMessage = Utils.format("Cannot understand remote event code {}", new Object[]{serverEventJson.getEventTypeId()});
                  RemoteEventHandlerTask.LOG.warn(ackEventMessage);
               }
            } catch (IOException var7) {
               ackEventStatus = AckEventStatus.ERROR;
               if (serverEvent == null) {
                  ackEventMessage = Utils.format("Can't parse event JSON", new Object[]{serverEventJson});
               } else {
                  ackEventMessage = Utils.format("Remote event type: '{}' encountered exception while being deserialized '{}'", new Object[]{serverEvent, var7.getMessage()});
               }

               RemoteEventHandlerTask.LOG.warn(ackEventMessage, var7);
            }

            if (serverEventJson.isRequiresAck()) {
               AckEvent ackEvent = new AckEvent(ackEventStatus, ackEventMessage);
               return new ClientEvent(serverEventJson.getEventId(), this.jobEventDestinationList, false, true, EventType.ACK_EVENT, ackEvent, null);
            } else {
               return null;
            }
         }
      }
   }

   class HeartbeatSender implements Runnable {
      private EventClient eventClient;

      public HeartbeatSender(EventClient eventClient) {
         this.eventClient = eventClient;
      }

      public void run() {
         try {
            this.callHeartBeatSender();
         } catch (Exception var2) {
            RemoteEventHandlerTask.LOG.warn("Cannot send heartbeat to SCH: {}", var2, var2);
         }

      }

      private void callHeartBeatSender() {
         RemoteEventHandlerTask.LOG.debug("HeartBeat sender started");
         long startTime = System.currentTimeMillis();
         this.eventClient.sendSyncEvents(RemoteEventHandlerTask.this.jobRunnerSdcHeartBeatUrl, new HashMap(), RemoteEventHandlerTask.this.requestHeader, null, 1L);
         long endTime = System.currentTimeMillis();
         RemoteEventHandlerTask.LOG.debug("HeartBeat sender ended");
         RemoteEventHandlerTask.logWarningIfAPICallTimeExceedsThreshold(RemoteEventHandlerTask.this.jobRunnerSdcHeartBeatUrl, 30000L, startTime, endTime);
      }
   }

   class SyncEventSender implements Callable {
      private final DataCollector remoteDataCollector;
      private final MessagingJsonToFromDto jsonToFromDto;
      private final long waitBetweenSendingStatusEvents;
      private RuntimeInfo runtimeInfo;
      private final SafeScheduledExecutorService syncEventsExecutorService;
      private final EventClient eventClient;
      private final Stopwatch stopWatch;
      private long delay;
      private int percentOfWaitIntervalBeforeSkip;

      public SyncEventSender(EventClient eventClient, DataCollector remoteDataCollector, MessagingJsonToFromDto jsonToFromDto, long waitBetweenSendingStatusEvents, RuntimeInfo runtimeInfo, SafeScheduledExecutorService syncEventsExecutorService, Stopwatch stopWatch, long delay, int percentOfWaitIntervalBeforeSkip) {
         this.eventClient = eventClient;
         this.remoteDataCollector = remoteDataCollector;
         this.jsonToFromDto = jsonToFromDto;
         this.waitBetweenSendingStatusEvents = waitBetweenSendingStatusEvents;
         this.runtimeInfo = runtimeInfo;
         this.syncEventsExecutorService = syncEventsExecutorService;
         this.delay = delay;
         this.stopWatch = stopWatch;
         this.percentOfWaitIntervalBeforeSkip = percentOfWaitIntervalBeforeSkip;
      }

      public Void call() {
         try {
            this.callSyncSender();
         } catch (Exception var5) {
            RemoteEventHandlerTask.LOG.warn("Cannot connect to send sync events: {}", var5.toString());
            RemoteEventHandlerTask.LOG.trace("Entire error message", var5);
         } finally {
            this.syncEventsExecutorService.schedule(RemoteEventHandlerTask.this.new SyncEventSender(this.eventClient, this.remoteDataCollector, this.jsonToFromDto, this.waitBetweenSendingStatusEvents, this.runtimeInfo, this.syncEventsExecutorService, this.stopWatch, this.delay, this.percentOfWaitIntervalBeforeSkip), this.delay, TimeUnit.MILLISECONDS);
         }

         return null;
      }

      private void callSyncSender() {
         long startTime;
         long endTime;
         if (RemoteEventHandlerTask.this.runtimeInfoEndpointAvailable) {
            try {
               Iterator var1 = this.remoteDataCollector.getUpdateRuntimeInfoEvents().iterator();

               while(var1.hasNext()) {
                  UpdateRuntimeInfoEvent runtimeInfoEvent = (UpdateRuntimeInfoEvent)var1.next();
                  RemoteEventHandlerTask.LOG.info(Utils.format("Sending runtime info event for remote pipeline '{}': {}", new Object[]{runtimeInfoEvent.getPipelineId(), runtimeInfoEvent.getAttributes()}));
                  startTime = System.currentTimeMillis();
                  this.eventClient.sendSyncEvents(RemoteEventHandlerTask.this.jobRunnerUpdateRuntimeInfoUrl, new HashMap(), RemoteEventHandlerTask.this.requestHeader, runtimeInfoEvent, 1L);
                  endTime = System.currentTimeMillis();
                  RemoteEventHandlerTask.LOG.info(Utils.format("Ended sending runtime info event for remote pipeline: '{}'", new Object[]{runtimeInfoEvent.getPipelineId()}));
                  RemoteEventHandlerTask.logWarningIfAPICallTimeExceedsThreshold(RemoteEventHandlerTask.this.jobRunnerUpdateRuntimeInfoUrl, 30000L, startTime, endTime);
               }
            } catch (Exception var11) {
               RemoteEventHandlerTask.LOG.error(Utils.format("Error while sending pipeline runtime information to DPM: {}", new Object[]{var11}), var11);
            }
         }

         Iterator var14;
         PipelineAndValidationStatus pipelineAndValidationStatus;
         if (this.stopWatch.isRunning() && this.stopWatch.elapsed(TimeUnit.MILLISECONDS) <= this.waitBetweenSendingStatusEvents) {
            try {
               List pipelineAndValidationStatuses = this.remoteDataCollector.getRemotePipelinesWithChanges();
               var14 = pipelineAndValidationStatuses.iterator();

               while(var14.hasNext()) {
                  pipelineAndValidationStatus = (PipelineAndValidationStatus)var14.next();
                  PipelineStatusEvent pipelineStatusEvent = RemoteEventHandlerTask.createPipelineStatusEvent(this.jsonToFromDto, pipelineAndValidationStatus);
                  RemoteEventHandlerTask.LOG.debug(Utils.format("Sending event for remote pipeline: '{}' in status: '{}' through sync thread", new Object[]{pipelineStatusEvent.getName(), pipelineStatusEvent.getPipelineStatus()}));
                  endTime = System.currentTimeMillis();
                  this.eventClient.sendSyncEvents(RemoteEventHandlerTask.this.jobRunnerPipelineStatusEventUrl, new HashMap(), RemoteEventHandlerTask.this.requestHeader, pipelineStatusEvent, 1L);
                  long endTimex = System.currentTimeMillis();
                  RemoteEventHandlerTask.LOG.debug(Utils.format("Ended sending event for remote pipeline: '{}' in status: '{}' through sync thread", new Object[]{pipelineStatusEvent.getName(), pipelineStatusEvent.getPipelineStatus()}));
                  RemoteEventHandlerTask.logWarningIfAPICallTimeExceedsThreshold(RemoteEventHandlerTask.this.jobRunnerPipelineStatusEventUrl, 30000L, endTime, endTimex);
               }
            } catch (Exception var10) {
               RemoteEventHandlerTask.LOG.error(Utils.format("Error while sending a single pipeline status to DPM: {}", new Object[]{var10}), var10);
            }
         } else {
            try {
               List pipelineStatusEventList = new ArrayList();
               this.stopWatch.reset();
               var14 = this.remoteDataCollector.getPipelines().iterator();

               while(var14.hasNext()) {
                  pipelineAndValidationStatus = (PipelineAndValidationStatus)var14.next();
                  pipelineStatusEventList.add(RemoteEventHandlerTask.createPipelineStatusEvent(this.jsonToFromDto, pipelineAndValidationStatus));
               }

               PipelineStatusEvents pipelineStatusEvents = new PipelineStatusEvents();
               pipelineStatusEvents.setPipelineStatusEventList(pipelineStatusEventList);
               RemoteEventHandlerTask.LOG.debug("Sending status of all pipelines through sync thread");
               startTime = System.currentTimeMillis();
               this.eventClient.sendSyncEvents(RemoteEventHandlerTask.this.jobRunnerPipelineStatusEventsUrl, new HashMap(), RemoteEventHandlerTask.this.requestHeader, pipelineStatusEvents, 1L);
               endTime = System.currentTimeMillis();
               RemoteEventHandlerTask.LOG.debug("Ended sending status of all pipelines through sync thread");
               RemoteEventHandlerTask.logWarningIfAPICallTimeExceedsThreshold(RemoteEventHandlerTask.this.jobRunnerPipelineStatusEventsUrl, 30000L, startTime, endTime);
               if (RemoteEventHandlerTask.hasElapsedWaitPercentInterval(this.stopWatch, this.waitBetweenSendingStatusEvents, this.percentOfWaitIntervalBeforeSkip)) {
                  RemoteEventHandlerTask.LOG.warn("Timer already past {}% of wait interval, so not going to send process metrics event", this.percentOfWaitIntervalBeforeSkip);
               } else {
                  RemoteEventHandlerTask.LOG.debug("Sending process metrics event through sync thread");
                  startTime = System.currentTimeMillis();
                  this.eventClient.sendSyncEvents(RemoteEventHandlerTask.this.jobRunnerSdcProcessMetricsEventUrl, new HashMap(), RemoteEventHandlerTask.this.requestHeader, RemoteEventHandlerTask.getSdcMetricsEvent(this.runtimeInfo), 1L);
                  endTime = System.currentTimeMillis();
                  RemoteEventHandlerTask.LOG.debug("Ended sending process metrics event through sync thread");
                  RemoteEventHandlerTask.logWarningIfAPICallTimeExceedsThreshold(RemoteEventHandlerTask.this.jobRunnerSdcProcessMetricsEventUrl, 30000L, startTime, endTime);
               }
            } catch (Exception var9) {
               RemoteEventHandlerTask.LOG.warn(Utils.format("Error while sending pipeline updates to DPM: '{}'", new Object[]{var9}), var9);
            }
         }

         if (!this.stopWatch.isRunning()) {
            this.stopWatch.start();
         }

      }
   }
}
