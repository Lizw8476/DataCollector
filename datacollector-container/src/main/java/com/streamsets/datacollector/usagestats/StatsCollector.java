package com.streamsets.datacollector.usagestats;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.MeteringParameters;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.task.Task;
import com.streamsets.pipeline.api.ErrorCode;

public interface StatsCollector extends Task {
   boolean isOpted();

   boolean isTelemetryActive();

   void setTelemetryActive(boolean var1);

   boolean isMeteringActive();

   void createPipeline(String var1);

   void previewPipeline(String var1);

   void registerPipeline(PipelineConfiguration var1, String var2, MeteringParameters var3);

   void loadPipeline(String var1, String var2);

   void startPipeline(PipelineConfiguration var1);

   void stopPipeline(PipelineConfiguration var1);

   void errorCode(ErrorCode var1);

   void incrementRecordCount(long var1);

   void previewStatusChanged(PreviewStatus var1, String var2, Previewer var3);

   void pipelineStatusChanged(PipelineStatus var1, PipelineConfiguration var2, Pipeline var3);

   TelemetryStatsInfo getTelemetryStatsInfo();

   void saveStats();

   ActiveStats getActiveStats();
}
