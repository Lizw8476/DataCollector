package com.streamsets.pipeline.stage.common.sqs;

import com.streamsets.pipeline.api.Label;

public enum AwsSqsConnectionGroups implements Label {
   SQS("Amazon SQS"),
   ADVANCED("Advanced");

   private final String label;

   private AwsSqsConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AwsSqsConnectionGroups[] $values() {
      return new AwsSqsConnectionGroups[]{SQS, ADVANCED};
   }
}
