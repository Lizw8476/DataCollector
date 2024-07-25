package com.streamsets.pipeline.lib.startPipeline;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PipelineIdType implements Label {
   ID("Pipeline ID"),
   TITLE("Pipeline Title");

   private final String label;

   private PipelineIdType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PipelineIdType[] $values() {
      return new PipelineIdType[]{ID, TITLE};
   }
}
