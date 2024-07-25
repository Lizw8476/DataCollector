package com.streamsets.pipeline.lib.aws;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SseOption implements Label {
   NONE("None"),
   S3("SSE-S3"),
   KMS("SSE-KMS"),
   CUSTOMER("SSE-C");

   private final String label;

   private SseOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SseOption[] $values() {
      return new SseOption[]{NONE, S3, KMS, CUSTOMER};
   }
}
