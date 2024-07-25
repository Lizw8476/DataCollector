package com.streamsets.datacollector.execution.metrics;

import com.codahale.metrics.MetricRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Stopwatch;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.event.client.impl.MovedDpmJerseyClientFilter;
import com.streamsets.datacollector.event.json.CounterJson;
import com.streamsets.datacollector.event.json.MeterJson;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.event.json.SDCMetricsJson;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.runner.cluster.SlaveCallbackManager;
import com.streamsets.datacollector.execution.runner.common.ThreadHealthReporter;
import com.streamsets.datacollector.http.SnappyWriterInterceptor;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.AggregatorUtil;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Named;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import org.glassfish.jersey.client.ClientConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MetricsEventRunnable implements Runnable {
   public static final String REFRESH_INTERVAL_PROPERTY = "ui.refresh.interval.ms";
   public static final int REFRESH_INTERVAL_PROPERTY_DEFAULT = 2000;
   private static final String DPM_PIPELINE_COMMIT_ID = "dpm.pipeline.commitId";
   private static final String DPM_JOB_ID = "dpm.job.id";
   private static final String REMOTE_TIMESERIES_URL = "REMOTE_TIMESERIES_URL";
   private static final String PIPELINE_COMMIT_ID = "PIPELINE_COMMIT_ID";
   private static final String JOB_ID = "JOB_ID";
   private static final String UPDATE_WAIT_TIME_MS = "UPDATE_WAIT_TIME_MS";
   public static final String TIME_SERIES_ANALYSIS = "TIME_SERIES_ANALYSIS";
   public static final String CONTROL_HUB_METRICS_URL = "timeseries/rest/v1/metrics";
   public static final String RUNNABLE_NAME = "MetricsEventRunnable";
   private static final Logger LOG = LoggerFactory.getLogger(MetricsEventRunnable.class);
   private final ConcurrentMap slaveMetrics = new ConcurrentHashMap();
   private ThreadHealthReporter threadHealthReporter;
   private final EventListenerManager eventListenerManager;
   private final SlaveCallbackManager slaveCallbackManager;
   private final PipelineStateStore pipelineStateStore;
   private final MetricRegistry metricRegistry;
   private final String name;
   private final String rev;
   private final int scheduledDelay;
   private final Configuration configuration;
   private final RuntimeInfo runtimeInfo;
   private BlockingQueue statsQueue;
   private PipelineConfiguration pipelineConfiguration;
   private MetricRegistryJson metricRegistryJson;
   private boolean isDPMPipeline = false;
   private String pipelineCommitId;
   private String jobId;
   private Integer waitTimeBetweenUpdates;
   private final int retryAttempts = 5;
   private boolean timeSeriesAnalysis = true;
   private volatile boolean isPipelineStopped = false;
   private Stopwatch stopwatch = null;

   @Inject
   public MetricsEventRunnable(@Named("name") String name, @Named("rev") String rev, Configuration configuration, PipelineStateStore pipelineStateStore, ThreadHealthReporter threadHealthReporter, EventListenerManager eventListenerManager, MetricRegistry metricRegistry, SlaveCallbackManager slaveCallbackManager, RuntimeInfo runtimeInfo) {
      this.threadHealthReporter = threadHealthReporter;
      this.eventListenerManager = eventListenerManager;
      this.slaveCallbackManager = slaveCallbackManager;
      this.pipelineStateStore = pipelineStateStore;
      this.metricRegistry = metricRegistry;
      this.name = name;
      this.rev = rev;
      this.scheduledDelay = configuration.get("ui.refresh.interval.ms", 2000);
      this.configuration = configuration;
      this.runtimeInfo = runtimeInfo;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   public void onStopOrFinishPipeline() {
      this.threadHealthReporter = null;
      if (this.isDPMPipeline) {
         this.sendMetricsInternal(true);
      }

   }

   public void setStatsQueue(BlockingQueue statsQueue) {
      this.statsQueue = statsQueue;
   }

   public void setPipelineConfiguration(PipelineConfiguration pipelineConfiguration) {
      this.pipelineConfiguration = pipelineConfiguration;
      this.initializeDPMMetricsVariables();
   }

   public void setMetricRegistryJson(MetricRegistryJson metricRegistryJson) {
      this.metricRegistryJson = metricRegistryJson;
   }

   private void sendMetricsInternal(boolean onPipelineStop) {
      if (LOG.isTraceEnabled()) {
         SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
         LOG.trace("MetricsEventRunnable Run - {}, Is pipeline stopped - {}", sdf.format(new Date()), onPipelineStop);
      }

      if (!this.isPipelineStopped) {
         synchronized(this) {
            if (!this.isPipelineStopped) {
               if (onPipelineStop) {
                  this.stopwatch = null;
                  this.isPipelineStopped = true;
               }

               this.doRun();
            }
         }
      }

   }

   public void run() {
      this.sendMetricsInternal(false);
   }

   private void doRun() {
      try {
         if (this.threadHealthReporter != null) {
            this.threadHealthReporter.reportHealth("MetricsEventRunnable", this.scheduledDelay, System.currentTimeMillis());
         }

         ObjectMapper objectMapper = ObjectMapperFactory.get();
         PipelineState state = this.pipelineStateStore.getState(this.name, this.rev);
         if (this.hasMetricEventListeners(state) || this.isDPMPipeline && (this.isWriteStatsToDPMDirectlyEnabled() || this.isStatAggregationEnabled())) {
            String metricsJSONStr;
            if (state.getExecutionMode() != ExecutionMode.CLUSTER_BATCH && state.getExecutionMode() != ExecutionMode.CLUSTER_YARN_STREAMING) {
               if ((state.getExecutionMode() == ExecutionMode.BATCH || state.getExecutionMode() == ExecutionMode.STREAMING) && this.metricRegistryJson != null) {
                  metricsJSONStr = objectMapper.writer().writeValueAsString(this.metricRegistryJson);
               } else {
                  metricsJSONStr = objectMapper.writer().writeValueAsString(this.metricRegistry);
               }
            } else {
               MetricRegistryJson json = this.getAggregatedMetrics();
               metricsJSONStr = objectMapper.writer().writeValueAsString(json);
            }

            if (this.hasMetricEventListeners(state)) {
               this.eventListenerManager.broadcastMetrics(this.name, metricsJSONStr);
            }

            if (this.isStatAggregationEnabled() && !this.isPipelineStopped) {
               AggregatorUtil.enqueStatsRecord(AggregatorUtil.createMetricJsonRecord(this.runtimeInfo.getId(), this.runtimeInfo.getMasterSDCId(), this.pipelineConfiguration.getMetadata(), false, this.timeSeriesAnalysis, false, metricsJSONStr), this.statsQueue, this.configuration);
            } else if (this.isDPMPipeline && this.isWriteStatsToDPMDirectlyEnabled() && state.getExecutionMode() != ExecutionMode.SLAVE) {
               this.sendMetricsToDPM(this.pipelineConfiguration, metricsJSONStr);
            }
         }
      } catch (IOException var5) {
         LOG.warn("Error while serializing metrics, {}", var5.toString(), var5);
      } catch (PipelineStoreException var6) {
         LOG.warn("Error while fetching status of pipeline,  {}", var6.toString(), var6);
      }

   }

   public MetricRegistryJson getAggregatedMetrics() {
      MetricRegistryJson aggregatedMetrics = new MetricRegistryJson();
      Map aggregatedCounters = new HashMap();
      Map aggregatedMeters = new HashMap();
      List slaves = new ArrayList();
      Iterator var5 = this.slaveCallbackManager.getSlaveCallbackList(CallbackObjectType.METRICS).iterator();

      MetricRegistryJson metrics;
      while(var5.hasNext()) {
         CallbackInfo callbackInfo = (CallbackInfo)var5.next();
         slaves.add(callbackInfo.getSdcURL());
         metrics = callbackInfo.getCallbackInfoHelper().getMetricRegistryJson();
         if (metrics != null) {
            this.slaveMetrics.put(callbackInfo.getSdcSlaveToken(), metrics);
         }
      }

      var5 = this.slaveMetrics.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         metrics = (MetricRegistryJson)entry.getValue();
         Map slaveCounters = metrics.getCounters();
         Map slaveMeters = metrics.getMeters();
         Iterator var10 = slaveCounters.entrySet().iterator();

         Map.Entry meterJsonEntry;
         while(var10.hasNext()) {
            meterJsonEntry = (Map.Entry)var10.next();
            CounterJson slaveCounter = (CounterJson)meterJsonEntry.getValue();
            CounterJson aggregatedCounter = (CounterJson)aggregatedCounters.getOrDefault(meterJsonEntry.getKey(), new CounterJson());
            aggregatedCounter.setCount(aggregatedCounter.getCount() + slaveCounter.getCount());
            aggregatedCounters.put((String)meterJsonEntry.getKey(), aggregatedCounter);
         }

         var10 = slaveMeters.entrySet().iterator();

         while(var10.hasNext()) {
            meterJsonEntry = (Map.Entry)var10.next();
            MeterJson slaveMeter = (MeterJson)meterJsonEntry.getValue();
            MeterJson aggregatedMeter = (MeterJson)aggregatedMeters.getOrDefault(meterJsonEntry.getKey(), new MeterJson());
            aggregatedMeter.setCount(aggregatedMeter.getCount() + slaveMeter.getCount());
            aggregatedMeter.setM1_rate(aggregatedMeter.getM1_rate() + slaveMeter.getM1_rate());
            aggregatedMeter.setM5_rate(aggregatedMeter.getM5_rate() + slaveMeter.getM5_rate());
            aggregatedMeter.setM15_rate(aggregatedMeter.getM15_rate() + slaveMeter.getM15_rate());
            aggregatedMeter.setM30_rate(aggregatedMeter.getM30_rate() + slaveMeter.getM30_rate());
            aggregatedMeter.setH1_rate(aggregatedMeter.getH1_rate() + slaveMeter.getH1_rate());
            aggregatedMeter.setH6_rate(aggregatedMeter.getH6_rate() + slaveMeter.getH6_rate());
            aggregatedMeter.setH12_rate(aggregatedMeter.getH12_rate() + slaveMeter.getH12_rate());
            aggregatedMeter.setH24_rate(aggregatedMeter.getH24_rate() + slaveMeter.getH24_rate());
            aggregatedMeter.setMean_rate(aggregatedMeter.getMean_rate() + slaveMeter.getMean_rate());
            aggregatedMeters.put((String)meterJsonEntry.getKey(), aggregatedMeter);
         }
      }

      aggregatedMetrics.setCounters(aggregatedCounters);
      aggregatedMetrics.setMeters(aggregatedMeters);
      aggregatedMetrics.setSlaves(slaves);
      return aggregatedMetrics;
   }

   public int getScheduledDelay() {
      return this.scheduledDelay;
   }

   public void clearSlaveMetrics() {
      this.slaveMetrics.clear();
   }

   private boolean isStatAggregationEnabled() {
      return null != this.statsQueue;
   }

   private boolean isWriteStatsToDPMDirectlyEnabled() {
      boolean isEnabled = false;
      StageConfiguration statsAggregatorStage = this.pipelineConfiguration.getStatsAggregatorStage();
      if (statsAggregatorStage == null || statsAggregatorStage.getStageName().equals("com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget")) {
         isEnabled = true;
      }

      return isEnabled;
   }

   private boolean hasMetricEventListeners(PipelineState state) {
      return this.eventListenerManager.hasMetricEventListeners(this.name) && state.getStatus().isActive();
   }

   protected boolean isRemotePipeline(PipelineState pipelineState) {
      Object isRemote = pipelineState.getAttributes().get("IS_REMOTE_PIPELINE");
      return isRemote != null && (Boolean)isRemote;
   }

   private void initializeDPMMetricsVariables() {
      try {
         PipelineState state = this.pipelineStateStore.getState(this.name, this.rev);
         this.isDPMPipeline = this.isRemotePipeline(state);
         if (this.isDPMPipeline && this.isWriteStatsToDPMDirectlyEnabled()) {
            PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(this.pipelineConfiguration, new ArrayList(), null, null, null);
            for (String key : pipelineConfigBean.constants.keySet()) {
               switch (key) {
                  case "PIPELINE_COMMIT_ID":
                     this.pipelineCommitId = (String)pipelineConfigBean.constants.get(key);
                     break;
                  case "JOB_ID":
                     this.jobId = (String)pipelineConfigBean.constants.get(key);
                     break;
                  case "UPDATE_WAIT_TIME_MS":
                     if (pipelineConfigBean.constants.get(key) != null) {
                        this.waitTimeBetweenUpdates = (Integer)pipelineConfigBean.constants.get(key);
                     } else {
                        this.waitTimeBetweenUpdates = 15000;
                     }
                     break;
                  case "TIME_SERIES_ANALYSIS":
                     if (pipelineConfigBean.constants.get(key) != null) {
                        this.timeSeriesAnalysis = (Boolean)pipelineConfigBean.constants.get(key);
                     } else {
                        this.timeSeriesAnalysis = true;
                     }
               }
            }
         }
      } catch (PipelineStoreException var7) {
         LOG.error(Utils.format("Error when reading pipeline state: {}", new Object[]{var7.getErrorMessage(), var7}));
      }

   }

   private void sendMetricsToDPM(PipelineConfiguration pipelineConfiguration, String metricsJSONStr) throws IOException {
      if (this.stopwatch == null || this.stopwatch.elapsed(TimeUnit.MILLISECONDS) > (long)this.waitTimeBetweenUpdates || this.isPipelineStopped) {
         SDCMetricsJson sdcMetricsJson = new SDCMetricsJson();
         sdcMetricsJson.setTimestamp(System.currentTimeMillis());
         sdcMetricsJson.setAggregated(false);
         sdcMetricsJson.setSdcId(this.runtimeInfo.getId());
         sdcMetricsJson.setMasterSdcId(this.runtimeInfo.getMasterSDCId());
         if (this.metricRegistryJson != null) {
            sdcMetricsJson.setMetrics(this.metricRegistryJson);
         } else {
            sdcMetricsJson.setMetrics((MetricRegistryJson)ObjectMapperFactory.get().readValue(metricsJSONStr, MetricRegistryJson.class));
         }

         Map metadata = new HashMap();
         if (pipelineConfiguration.getMetadata() != null && !pipelineConfiguration.getMetadata().isEmpty()) {
            Iterator var5 = pipelineConfiguration.getMetadata().entrySet().iterator();

            while(var5.hasNext()) {
               Map.Entry e = (Map.Entry)var5.next();
               if (e.getValue() instanceof String) {
                  metadata.put((String)e.getKey(), (String)e.getValue());
               }
            }
         }

         metadata.put("dpm.pipeline.commitId", this.pipelineCommitId);
         metadata.put("dpm.job.id", this.jobId);
         metadata.put("timeSeriesAnalysis", String.valueOf(this.timeSeriesAnalysis));
         sdcMetricsJson.setMetadata(metadata);
         if (sdcMetricsJson.getMetrics() != null) {
            this.sendUpdate(ImmutableList.of(sdcMetricsJson));
         }

         if (this.stopwatch == null) {
            this.stopwatch = Stopwatch.createStarted();
         } else {
            this.stopwatch.reset().start();
         }
      }

   }

   private void sendUpdate(List sdcMetricsJsonList) {
      int delaySecs = 1;
      int attempts = 0;

      while(attempts < 5) {
         if (attempts > 0) {
            delaySecs *= 2;
            delaySecs = Math.min(delaySecs, 60);
            LOG.warn("Post attempt '{}', waiting for '{}' seconds before retrying ...", attempts, delaySecs);
            sleep(delaySecs);
         }

         ++attempts;
         Response response = null;

         try {
            DpmClientInfo clientInfo = (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
            ClientConfig clientConfig = new ClientConfig();
            clientConfig.register(new MovedDpmJerseyClientFilter(clientInfo));
            clientConfig.register(SnappyWriterInterceptor.class);
            String remoteTimeSeriesUrl = clientInfo.getDpmBaseUrl() + "timeseries/rest/v1/metrics";
            ClientBuilder.newBuilder();
            Client client = ClientBuilder.newClient(clientConfig);
            WebTarget webTarget = client.target(remoteTimeSeriesUrl);
            Invocation.Builder invocationBuilder = webTarget.request().header("X-Requested-By", "SDC");
            invocationBuilder.header("X-Requested-By", "SDC");
            clientInfo.getHeaders().entrySet().forEach((e) -> {
               invocationBuilder.header((String)e.getKey(), e.getValue());
            });
            response = invocationBuilder.post(Entity.json(sdcMetricsJsonList));
            if (response.getStatus() == 200) {
               LOG.trace("Sending metrics was successful");
               return;
            }

            if (response.getStatus() == 503) {
               LOG.warn("Error writing to time-series app: Control Hub unavailable");
               continue;
            }

            String errorResponseMessage;
            if (response.getStatus() != 403) {
               errorResponseMessage = (String)response.readEntity(String.class);
               LOG.error(Utils.format("Error writing to Control Hub: {}", new Object[]{errorResponseMessage}));
               continue;
            }

            errorResponseMessage = (String)response.readEntity(String.class);
            LOG.error(Utils.format("Error writing to Control Hub: {}", new Object[]{errorResponseMessage}));
         } catch (Exception var15) {
            LOG.error(Utils.format("Error writing to Control Hub: {}", new Object[]{var15.toString(), var15}));
            continue;
         } finally {
            if (response != null) {
               response.close();
            }

         }

         return;
      }

      LOG.warn("Unable to write metrics to Control Hub after {} attempts", 5);
   }

   public static void sleep(int secs) {
      try {
         Thread.sleep((long)(secs * 1000));
      } catch (InterruptedException var3) {
         String msg = "Interrupted while attempting to fetch latest Metrics from Control Hub";
         LOG.error(msg);
         throw new RuntimeException(msg, var3);
      }
   }
}
