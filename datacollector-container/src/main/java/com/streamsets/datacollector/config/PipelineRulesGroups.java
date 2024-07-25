package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.Label;

public enum PipelineRulesGroups implements Label {
   NOTIFICATIONS("Notifications");

   private final String label;

   private PipelineRulesGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PipelineRulesGroups[] $values() {
      return new PipelineRulesGroups[]{NOTIFICATIONS};
   }
}
