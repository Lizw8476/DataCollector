package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.Label;

public enum PipelineFragmentGroups implements Label {
   PARAMETERS("Parameters");

   private final String label;

   private PipelineFragmentGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PipelineFragmentGroups[] $values() {
      return new PipelineFragmentGroups[]{PARAMETERS};
   }
}
