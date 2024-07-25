package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OracleCDCSourceMiningState implements Label {
   ACTIVE("Active", "Active"),
   PAUSED("Paused", "Paused for %s seconds");

   private final String label;
   private final String caption;

   private OracleCDCSourceMiningState(String label, String caption) {
      this.label = label;
      this.caption = caption;
   }

   public String getLabel() {
      return this.label;
   }

   public String getCaption() {
      return this.caption;
   }

   // $FF: synthetic method
   private static OracleCDCSourceMiningState[] $values() {
      return new OracleCDCSourceMiningState[]{ACTIVE, PAUSED};
   }
}
