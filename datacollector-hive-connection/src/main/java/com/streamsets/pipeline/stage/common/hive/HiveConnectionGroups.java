package com.streamsets.pipeline.stage.common.hive;

import com.streamsets.pipeline.api.Label;

public enum HiveConnectionGroups implements Label {
   HIVE("Hive");

   private final String label;

   private HiveConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HiveConnectionGroups[] $values() {
      return new HiveConnectionGroups[]{HIVE};
   }
}
