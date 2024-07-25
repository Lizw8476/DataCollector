package com.streamsets.datacollector.provisioning;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.event.handler.remote.RemoteDataCollector;
import com.streamsets.datacollector.json.EngineHeartbeatJson;
import com.streamsets.datacollector.json.EngineHeartbeatResponseJson;
import com.streamsets.datacollector.json.EngineStartupJson;
import com.streamsets.datacollector.json.EngineStatus;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricSafeScheduledExecutorService;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.task.Task.Status;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProvisioningHeartbeaterTask extends AbstractTask {
   private static final Logger LOG = LoggerFactory.getLogger(ProvisioningHeartbeaterTask.class);
   public static final String DPM_PROVISIONING_HEARTBEAT_ENABLED = "dpm.provisioning.heartbeat.enabled";
   public static final boolean DPM_PROVISIONING_HEARTBEAT_ENABLED_DEFAULT = false;
   public static final int DEFAULT_HEARTBEAT_FREQUENCY = 10;
   private final ProvisioningRestClient restClient;
   private final SafeScheduledExecutorService heartbeatExecutor;
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final RemoteDataCollector remoteDataCollector;
   private final long startupTime;
   private final boolean enabled;
   private long heartbeatFrequency;
   private EngineStatus currentEngineStatus;
   private String currentEngineStatusDetailMessage;

   @Inject
   public ProvisioningHeartbeaterTask(Configuration configuration, RuntimeInfo runtimeInfo, BuildInfo buildInfo, RemoteDataCollector remoteDataCollector) {
      super("PROVISIONING_HEARTBEATER");
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.remoteDataCollector = remoteDataCollector;
      this.restClient = this.createRestClient(runtimeInfo);
      this.startupTime = System.currentTimeMillis();
      this.heartbeatExecutor = this.createHeartbeatExecutor(runtimeInfo);
      this.heartbeatFrequency = 10L;
      this.enabled = configuration.get("dpm.provisioning.heartbeat.enabled", false);
      this.currentEngineStatus = EngineStatus.OK;
      this.currentEngineStatusDetailMessage = "";
   }

   @VisibleForTesting
   long getStartupTime() {
      return this.startupTime;
   }

   @VisibleForTesting
   protected ProvisioningRestClient createRestClient(RuntimeInfo runtimeInfo) {
      return new ProvisioningRestClient(runtimeInfo);
   }

   @VisibleForTesting
   protected SafeScheduledExecutorService createHeartbeatExecutor(RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(1, "ProvisioningHeartbeaterTask", runtimeInfo.getMetrics());
   }

   protected void runTask() {
      if (!this.enabled) {
         LOG.info("ProvisioningHeartbeaterTask is disabled");
      } else {
         LOG.info("Sending startup message to Provisioning");
         EngineStartupJson json = new EngineStartupJson();
         json.setUrl(this.runtimeInfo.getBaseHttpUrl(false));
         json.setVersion(this.buildInfo.getVersion());
         json.setBuildTime(this.buildInfo.getBuiltDate());
         json.setJavaVersion(System.getProperty("java.runtime.version"));
         json.setInitialHeartbeat(new EngineHeartbeatJson());
         this.populateHeartbeat(json.getInitialHeartbeat());

         try {
            this.restClient.startup(json);
         } catch (ProvisioningRestClient.RestException var3) {
            throw new RuntimeException("Exception sending startup message: " + var3.getMessage(), var3);
         }

         this.currentEngineStatus = EngineStatus.OK;
         this.currentEngineStatusDetailMessage = "";
         LOG.info("Scheduling heartbeat to run every {} seconds", this.heartbeatFrequency);
         this.heartbeatExecutor.schedule(this::heartbeat, this.heartbeatFrequency, TimeUnit.SECONDS);
      }
   }

   @VisibleForTesting
   synchronized void heartbeat() {
      if (this.getStatus() != Status.STOPPED) {
         try {
            EngineHeartbeatJson json = new EngineHeartbeatJson();
            this.populateHeartbeat(json);
            EngineHeartbeatResponseJson response = this.restClient.heartbeat(json);
            if (this.heartbeatFrequency != response.getHeatbeatFrequency()) {
               this.heartbeatFrequency = response.getHeatbeatFrequency();
               LOG.debug("Changing heartbeat to run every {} seconds", this.heartbeatFrequency);
            }

            this.handleShutdownOrRestart(response.getLastShutdownRequested(), response.getLastRestartRequested());
            this.currentEngineStatus = EngineStatus.OK;
            this.currentEngineStatusDetailMessage = "";
         } catch (ProvisioningRestClient.RestException var6) {
            LOG.error("Error sending heartbeat: {}", var6.getMessage(), var6);
            this.currentEngineStatus = EngineStatus.ERROR;
            this.currentEngineStatusDetailMessage = Utils.format("Error sending heartbeat: {}", new Object[]{var6.getMessage()});
         } finally {
            if (this.getStatus() != Status.STOPPED) {
               this.heartbeatExecutor.schedule(this::heartbeat, this.heartbeatFrequency, TimeUnit.SECONDS);
            }

         }

      }
   }

   private void populateHeartbeat(EngineHeartbeatJson json) {
      json.setCpuLoad(this.getCpuLoad());
      json.setMemoryUsed(this.getMemoryUsed());
      json.setMemoryTotal(this.getMaxMemory());

      try {
         json.setPipelineCount((long)this.remoteDataCollector.getPipelineCount());
      } catch (PipelineException var3) {
         json.setPipelineCount(-1L);
         LOG.error("Error determining pipeline count: {}", var3.getMessage(), var3);
         this.currentEngineStatus = EngineStatus.ERROR;
         this.currentEngineStatusDetailMessage = Utils.format("Error determining pipeline count: {}", new Object[]{var3.getMessage()});
      }

      json.setEngineStatus(this.currentEngineStatus);
      json.setEngineStatusDetailMessage(this.currentEngineStatusDetailMessage);
   }

   @VisibleForTesting
   void handleShutdownOrRestart(long lastShutdownTime, long lastRestartTime) {
      int exitCode = -1;
      if (lastRestartTime > this.startupTime) {
         LOG.info("Initiating restart requested by SCH");
         exitCode = 88;
      } else if (lastShutdownTime > this.startupTime) {
         LOG.info("Initiating shutdown requested by SCH");
         exitCode = 0;
      }

      if (exitCode >= 0) {
         this.stop();
         this.runtimeInfo.shutdown(exitCode);
      }

   }

   @VisibleForTesting
   protected double getCpuLoad() {
      OperatingSystemMXBean osBean = (OperatingSystemMXBean)ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
      return osBean.getProcessCpuLoad() * 100.0;
   }

   @VisibleForTesting
   protected long getMemoryUsed() {
      Runtime runtime = Runtime.getRuntime();
      return runtime.totalMemory() - runtime.freeMemory();
   }

   @VisibleForTesting
   protected long getMaxMemory() {
      Runtime runtime = Runtime.getRuntime();
      return runtime.maxMemory();
   }

   protected synchronized void stopTask() {
      if (this.enabled) {
         LOG.info("Sending shutdown heartbeat");
         this.heartbeatExecutor.shutdown();
         EngineHeartbeatJson json = new EngineHeartbeatJson();
         json.setEngineStatus(EngineStatus.SHUTDOWN);
         json.setEngineStatusDetailMessage("Received shutdown command from Control Hub");

         try {
            this.restClient.heartbeat(json);
         } catch (ProvisioningRestClient.RestException var3) {
            throw new RuntimeException("Exception sending shutdown message: " + var3.getMessage(), var3);
         }
      }
   }
}
