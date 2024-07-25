package com.streamsets.datacollector.antennadoctor.engine.context;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;

public class AntennaDoctorContext {
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final Configuration configuration;
   private final StageLibraryTask stageLibraryTask;

   public AntennaDoctorContext(RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, StageLibraryTask stageLibraryTask) {
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.configuration = configuration;
      this.stageLibraryTask = stageLibraryTask;
   }

   public RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   public BuildInfo getBuildInfo() {
      return this.buildInfo;
   }

   public StageLibraryTask getStageLibraryTask() {
      return this.stageLibraryTask;
   }

   public Configuration getConfiguration() {
      return this.configuration;
   }

   public AntennaDoctorStageContext forStage(StageDefinition stageDefinition, StageConfiguration stageConfiguration, PipelineConfiguration pipelineConfiguration) {
      return new AntennaDoctorStageContext(stageDefinition, stageConfiguration, pipelineConfiguration, this.runtimeInfo, this.buildInfo, this.configuration, this.stageLibraryTask);
   }
}
