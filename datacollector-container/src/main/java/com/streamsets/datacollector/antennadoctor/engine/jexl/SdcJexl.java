package com.streamsets.datacollector.antennadoctor.engine.jexl;

import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorContext;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import java.util.List;
import java.util.stream.Collectors;

public class SdcJexl {
   private final AntennaDoctorContext context;

   public SdcJexl(AntennaDoctorContext context) {
      this.context = context;
   }

   public BuildInfo getBuildInfo() {
      return this.context.getBuildInfo();
   }

   public RuntimeInfo getRuntimeInfo() {
      return this.context.getRuntimeInfo();
   }

   public Configuration getConfiguration() {
      return this.context.getConfiguration();
   }

   public List stagelibNames() {
      return (List)this.context.getStageLibraryTask().getLoadedStageLibraries().stream().map(StageLibraryDefinition::getName).collect(Collectors.toList());
   }

   public StageLibraryTask getStageLibraryTask() {
      return this.context.getStageLibraryTask();
   }
}
