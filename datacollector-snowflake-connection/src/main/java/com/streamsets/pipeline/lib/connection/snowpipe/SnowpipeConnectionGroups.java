package com.streamsets.pipeline.lib.connection.snowpipe;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SnowpipeConnectionGroups implements Label {
   SNOWPIPE("Snowpipe");

   private final String label;

   private SnowpipeConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnowpipeConnectionGroups[] $values() {
      return new SnowpipeConnectionGroups[]{SNOWPIPE};
   }
}
