package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.Label;

public enum S3ACLType implements Label {
   DEFAULT("Default"),
   BUCKET_OWNER_FULL_CONTROL("Bucket Owner Full Control");

   private final String label;

   private S3ACLType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static S3ACLType[] $values() {
      return new S3ACLType[]{DEFAULT, BUCKET_OWNER_FULL_CONTROL};
   }
}
