package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PostProcessingOptions implements Label {
   NONE("None"),
   ARCHIVE("Archive"),
   DELETE("Delete");

   private final String label;

   private PostProcessingOptions(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PostProcessingOptions[] $values() {
      return new PostProcessingOptions[]{NONE, ARCHIVE, DELETE};
   }
}
