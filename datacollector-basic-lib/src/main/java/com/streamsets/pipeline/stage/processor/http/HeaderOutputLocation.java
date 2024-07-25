package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HeaderOutputLocation implements Label {
   HEADER("Record Header"),
   FIELD("Record Field"),
   NONE("None");

   private final String label;

   private HeaderOutputLocation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HeaderOutputLocation[] $values() {
      return new HeaderOutputLocation[]{HEADER, FIELD, NONE};
   }
}
