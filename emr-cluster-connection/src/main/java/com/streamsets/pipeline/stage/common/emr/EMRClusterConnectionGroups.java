package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.Label;

public enum EMRClusterConnectionGroups implements Label {
   EMR("EMR"),
   BOOTSTRAP_ACTIONS("Bootstrap Actions");

   private final String label;

   private EMRClusterConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EMRClusterConnectionGroups[] $values() {
      return new EMRClusterConnectionGroups[]{EMR, BOOTSTRAP_ACTIONS};
   }
}
