package com.streamsets.datacollector.runner;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.production.BadRecordsHandler;
import com.streamsets.datacollector.runner.production.StatsAggregationHandler;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import java.util.List;

public interface PipelineRunner extends PipelineFinisherDelegate {
   BuildInfo getBuildInfo();

   RuntimeInfo getRuntimeInfo();

   boolean isPreview();

   MetricRegistry getMetrics();

   void runLifecycleEvent(Record var1, StageRuntime var2) throws StageException, PipelineRuntimeException;

   void run(SourcePipe var1, List var2, BadRecordsHandler var3, StatsAggregationHandler var4) throws StageException, PipelineRuntimeException;

   void run(SourcePipe var1, List var2, BadRecordsHandler var3, List var4, StatsAggregationHandler var5) throws StageException, PipelineRuntimeException;

   void destroy(SourcePipe var1, List var2, BadRecordsHandler var3, StatsAggregationHandler var4) throws StageException, PipelineRuntimeException;

   List getBatchesOutput();

   void setObserver(Observer var1);

   void registerListener(BatchListener var1);

   MetricRegistryJson getMetricRegistryJson();

   void errorNotification(SourcePipe var1, List var2, Throwable var3);

   void setRuntimeConfiguration(PipeContext var1, PipelineConfiguration var2, PipelineConfigBean var3);
}
