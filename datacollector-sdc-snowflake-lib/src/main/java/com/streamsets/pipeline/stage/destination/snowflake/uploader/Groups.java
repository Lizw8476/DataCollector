package com.streamsets.pipeline.stage.destination.snowflake.uploader;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   DESTINATION("Snowflake Connection Info"),
   STAGE("Stage Configuration"),
   DATA_DEFAULTS("Data Defaults");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{DESTINATION, STAGE, DATA_DEFAULTS};
   }
}
