package com.streamsets.pipeline.lib.startJob;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum JobIdType implements Label {
   ID("Job ID"),
   NAME("Job Name");

   private final String label;

   private JobIdType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JobIdType[] $values() {
      return new JobIdType[]{ID, NAME};
   }
}
