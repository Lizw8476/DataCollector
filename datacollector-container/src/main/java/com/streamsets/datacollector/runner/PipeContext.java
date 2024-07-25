package com.streamsets.datacollector.runner;

public class PipeContext implements StagePipe.Context {
   private final RuntimeStats runtimeStats = new RuntimeStats();

   public RuntimeStats getRuntimeStats() {
      return this.runtimeStats;
   }
}
