package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.Label;

public enum BootstrapActionSource implements Label {
   IN_S3("Executable Files in S3"),
   IN_PIPELINE("Defined in Pipeline");

   private final String label;

   private BootstrapActionSource(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static BootstrapActionSource[] $values() {
      return new BootstrapActionSource[]{IN_S3, IN_PIPELINE};
   }
}
