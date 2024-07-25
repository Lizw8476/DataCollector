package com.streamsets.stage.config.s3;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.lib.aws.s3.S3Accessor;

public class S3StageConfigContext {
   private final String bucket;
   private final String keyPrefix;
   private final S3Accessor s3Accessor;

   public static Builder builder() {
      return new Builder();
   }

   public S3StageConfigContext(String bucket, String keyPrefix, S3Accessor s3Accessor) {
      this.bucket = bucket;
      this.keyPrefix = keyPrefix;
      this.s3Accessor = s3Accessor;
   }

   public String getBucket() {
      return this.bucket;
   }

   public String getKeyPrefix() {
      return this.keyPrefix;
   }

   public S3Accessor getS3Accessor() {
      return this.s3Accessor;
   }

   public static class Builder {
      private String bucket;
      private String keyPrefix;
      private S3Accessor s3Accessor;

      public Builder setBucket(String bucket) {
         this.bucket = bucket;
         return this;
      }

      public Builder setKeyPrefix(String keyPrefix) {
         this.keyPrefix = keyPrefix;
         return this;
      }

      public Builder setS3Accessor(S3Accessor s3Accessor) {
         this.s3Accessor = s3Accessor;
         return this;
      }

      public S3StageConfigContext build() {
         Preconditions.checkState(this.bucket != null, "bucket cannot be NULL");
         Preconditions.checkState(this.keyPrefix != null, "keyPrefix cannot be NULL");
         Preconditions.checkState(this.s3Accessor != null, "s3Accessor cannot be NULL");
         return new S3StageConfigContext(this.bucket, this.keyPrefix, this.s3Accessor);
      }
   }
}
