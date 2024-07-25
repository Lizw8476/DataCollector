package com.streamsets.pipeline.stage.common.s3;

import com.streamsets.pipeline.api.Label;

public enum AwsS3ConnectionGroups implements Label {
   S3("Amazon S3"),
   ADVANCED("Advanced");

   private final String label;

   private AwsS3ConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AwsS3ConnectionGroups[] $values() {
      return new AwsS3ConnectionGroups[]{S3, ADVANCED};
   }
}
