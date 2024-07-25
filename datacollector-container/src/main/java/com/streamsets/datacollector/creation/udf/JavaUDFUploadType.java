package com.streamsets.datacollector.creation.udf;

import com.streamsets.pipeline.api.Label;

public enum JavaUDFUploadType implements Label {
   INLINE("Inline"),
   JAR("Jar File");

   private final String label;

   private JavaUDFUploadType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JavaUDFUploadType[] $values() {
      return new JavaUDFUploadType[]{INLINE, JAR};
   }
}
