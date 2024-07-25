package com.streamsets.pipeline.lib.connection.snowflake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SnowflakeConnectionGroups implements Label {
   DESTINATION("Snowflake Connection Info");

   private final String label;

   private SnowflakeConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnowflakeConnectionGroups[] $values() {
      return new SnowflakeConnectionGroups[]{DESTINATION};
   }
}
