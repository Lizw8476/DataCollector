package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum LogMinerQueryStrategyValues implements Label {
   TABLE("Table's Name"),
   OBJECT("Table's Object");

   private final String label;

   private LogMinerQueryStrategyValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LogMinerQueryStrategyValues[] $values() {
      return new LogMinerQueryStrategyValues[]{TABLE, OBJECT};
   }
}
