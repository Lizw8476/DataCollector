package com.streamsets.pipeline.stage.lib.kinesis;

import com.streamsets.pipeline.api.Label;

public enum AwsKinesisConnectionGroups implements Label {
   KINESIS("Kinesis"),
   ADVANCED("Advanced");

   private final String label;

   private AwsKinesisConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AwsKinesisConnectionGroups[] $values() {
      return new AwsKinesisConnectionGroups[]{KINESIS, ADVANCED};
   }
}
