package com.streamsets.datacollector.antennadoctor.engine.context;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;

public class AntennaDoctorStageContext extends AntennaDoctorPipelineContext {
   private final StageDefinition stageDefinition;
   private final StageConfiguration stageConfiguration;

   public AntennaDoctorStageContext(StageDefinition stageDefinition, StageConfiguration stageConfiguration, PipelineConfiguration pipelineConfiguration, RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, StageLibraryTask stageLibraryTask) {
      super(pipelineConfiguration, runtimeInfo, buildInfo, configuration, stageLibraryTask);
      this.stageConfiguration = stageConfiguration;
      this.stageDefinition = stageDefinition;
   }

   public StageDefinition getStageDefinition() {
      return this.stageDefinition;
   }

   public StageConfiguration getStageConfiguration() {
      return this.stageConfiguration;
   }
}
