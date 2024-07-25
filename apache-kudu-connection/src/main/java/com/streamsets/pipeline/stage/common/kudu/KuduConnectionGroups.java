package com.streamsets.pipeline.stage.common.kudu;

import com.streamsets.pipeline.api.Label;

public enum KuduConnectionGroups implements Label {
   KUDU("Kudu"),
   ADVANCED("Advanced");

   private final String label;

   private KuduConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KuduConnectionGroups[] $values() {
      return new KuduConnectionGroups[]{KUDU, ADVANCED};
   }
}
