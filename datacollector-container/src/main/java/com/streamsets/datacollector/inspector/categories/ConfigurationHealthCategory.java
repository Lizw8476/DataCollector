package com.streamsets.datacollector.inspector.categories;

import com.streamsets.datacollector.execution.executor.ExecutorModule;
import com.streamsets.datacollector.inspector.HealthCategory;
import com.streamsets.datacollector.inspector.model.HealthCategoryResult;
import com.streamsets.datacollector.inspector.model.HealthCheck;
import com.streamsets.datacollector.util.Configuration;

public class ConfigurationHealthCategory implements HealthCategory {
   public String getName() {
      return "Data Collector Configuration";
   }

   public HealthCategoryResult inspectHealth(HealthCategory.Context context) {
      HealthCategoryResult.Builder builder = new HealthCategoryResult.Builder(this);
      Configuration configuration = context.getConfiguration();
      int maxBatchSizeForPreview = configuration.get("preview.maxBatchSize", 1000);
      builder.addHealthCheck("Max Batch Size for Preview", HealthCheck.Severity.smallerIsBetter((long)maxBatchSizeForPreview, 2000L, 5000L)).withValue(maxBatchSizeForPreview).withDescription("Maximal number of records that can be created in a single batch while in preview. Controlled by {} in sdc.properties", "preview.maxBatchSize");
      int maxBatchSize = configuration.get("production.maxBatchSize", 50000);
      builder.addHealthCheck("Max Batch Size", HealthCheck.Severity.smallerIsBetter((long)maxBatchSize, 50000L, 100000L)).withValue(maxBatchSize).withDescription("Maximal number of records that origin should create in a single batch while running a pipeline. Controlled by {} in sdc.properties", "production.maxBatchSize");
      int maxErrorRecordsPerStage = configuration.get("production.maxErrorRecordsPerStage", 100);
      builder.addHealthCheck("Max Error Records Per Stage", HealthCheck.Severity.smallerIsBetter((long)maxErrorRecordsPerStage, 101L, 1000L)).withValue(maxErrorRecordsPerStage).withDescription("Maximal number of error records that should be kept in memory while pipeline is running per each stage of each running pipeline. Controlled by {} in sdc.properties", "production.maxErrorRecordsPerStage");
      int maxPipelineErrors = configuration.get("production.maxPipelineErrors", 100);
      builder.addHealthCheck("Max Pipeline Errors", HealthCheck.Severity.smallerIsBetter((long)maxPipelineErrors, 101L, 1000L)).withValue(maxPipelineErrors).withDescription("Maximal number of errors that should be kept in memory while pipeline is running per running each pipeline. Controlled by {} in sdc.properties", "production.maxPipelineErrors");
      int maxLogTailers = configuration.get("max.logtail.concurrent.requests", 5);
      builder.addHealthCheck("Max Log Tailers", HealthCheck.Severity.smallerIsBetter((long)maxLogTailers, 6L, 20L)).withValue(maxLogTailers).withDescription("Maximal number of concurrent sessions that can be tailing logs in Data Collector Logs view. Controlled by {} in sdc.properties", "max.logtail.concurrent.requests");
      int maxPrivateStageLoaders = configuration.get("max.stage.private.classloaders", 50);
      builder.addHealthCheck("Max Private ClassLoader", HealthCheck.Severity.smallerIsBetter((long)maxPrivateStageLoaders, 51L, 150L)).withValue(maxLogTailers).withDescription("Maximal number of stages that requires separate instance of a classloader that can be running at a time. Controlled by {} in sdc.properties", "max.stage.private.classloaders");
      int maxRunnerSize = ExecutorModule.getRunnerSize(configuration);
      builder.addHealthCheck("Max Runner Size", HealthCheck.Severity.smallerIsBetter((long)maxRunnerSize, 100L, 500L)).withValue(maxRunnerSize).withDescription("Maximal size of thread pool that is responsible for running pipelines. Controlled by {} in sdc.properties", "runner.thread.pool.size");
      int maxPipelineRunnerSize = configuration.get("pipeline.max.runners.count", 50);
      builder.addHealthCheck("Max Pipeline Runner Size", HealthCheck.Severity.smallerIsBetter((long)maxPipelineRunnerSize, 51L, 100L)).withValue(maxPipelineRunnerSize).withDescription("Maximal number of Pipeline Runners a single multi threaded pipeline can create. Controlled by {} in sdc.properties", "pipeline.max.runners.count");
      boolean webSocketTunnelingEnabled = configuration.get("dpm.tunneling.enabled", true);
      builder.addHealthCheck("WebSocket Tunneling Enabled", HealthCheck.Severity.trueIsBest(webSocketTunnelingEnabled)).withValue(webSocketTunnelingEnabled).withDescription("Indicates if WebSocket tunneling is enabled for communication with Control Hub. Controlled by {} in sdc.properties", "dpm.tunneling.enabled");
      return builder.build();
   }
}
