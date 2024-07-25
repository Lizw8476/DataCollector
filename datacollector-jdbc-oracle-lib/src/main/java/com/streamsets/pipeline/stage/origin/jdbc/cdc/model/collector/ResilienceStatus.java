package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum ResilienceStatus {
   HEALTHY("Healthy"),
   DATABASE("Recovering Database Connection"),
   LOGMINER("Recovering LogMiner Session");

   private final String label;

   private ResilienceStatus(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ResilienceStatus[] $values() {
      return new ResilienceStatus[]{HEALTHY, DATABASE, LOGMINER};
   }
}
