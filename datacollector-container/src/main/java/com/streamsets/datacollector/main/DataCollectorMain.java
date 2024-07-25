package com.streamsets.datacollector.main;

import com.streamsets.datacollector.restapi.WebServerAgentCondition;
import java.lang.instrument.Instrumentation;
import java.util.List;
import java.util.concurrent.Callable;

public class DataCollectorMain extends Main {
   public DataCollectorMain() {
      super(MainStandalonePipelineManagerModule.class, null);
   }

   public DataCollectorMain(Object module, Callable taskStopCondition) {
      super(module, taskStopCondition);
   }

   public static void setContext(ClassLoader apiCL, ClassLoader containerCL, List moduleCLs, Instrumentation instrumentation) {
      RuntimeModule.setStageLibraryClassLoaders(moduleCLs);
   }

   public static void main(String[] args) throws Exception {
      int exitStatus = 0;
      if (!WebServerAgentCondition.canContinue()) {
         exitStatus = (new DataCollectorMain(MainStandalonePipelineManagerModule.class, WebServerAgentCondition::getReceivedCredentials)).doMain();
      }

      if (exitStatus == 0) {
         exitStatus = (new DataCollectorMain()).doMain();
      }

      System.exit(exitStatus);
   }
}
