package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.Label;

public enum EMRServerlessConnectionGroups implements Label {
   EMR("EMR Serverless");

   private final String label;

   private EMRServerlessConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EMRServerlessConnectionGroups[] $values() {
      return new EMRServerlessConnectionGroups[]{EMR};
   }
}
