package com.streamsets.stage.config.gcs;

import com.google.common.base.Preconditions;

public class GCSStageConfigContext {
   private final String bucket;
   private final String blobPrefix;
   private final GCSAccessor gcsAccessor;

   public static Builder builder() {
      return new Builder();
   }

   public GCSStageConfigContext(String bucket, String blobPrefix, GCSAccessor gcsAccessor) {
      this.bucket = bucket;
      this.blobPrefix = blobPrefix;
      this.gcsAccessor = gcsAccessor;
   }

   public String getBucket() {
      return this.bucket;
   }

   public String getBlobPrefix() {
      return this.blobPrefix;
   }

   public GCSAccessor getGCSAccessor() {
      return this.gcsAccessor;
   }

   public static class Builder {
      private String bucket;
      private String blobPrefix;
      private GCSAccessor gcsAccessor;

      public Builder setBucket(String bucket) {
         this.bucket = bucket;
         return this;
      }

      public Builder setBlobPrefix(String blobPrefix) {
         this.blobPrefix = blobPrefix;
         return this;
      }

      public Builder setGCSAccessor(GCSAccessor gcsAccessor) {
         this.gcsAccessor = gcsAccessor;
         return this;
      }

      public GCSStageConfigContext build() {
         Preconditions.checkState(this.bucket != null, "bucket cannot be NULL");
         Preconditions.checkState(this.blobPrefix != null, "blobPrefix cannot be NULL");
         Preconditions.checkState(this.gcsAccessor != null, "gcsAccessor cannot be NULL");
         return new GCSStageConfigContext(this.bucket, this.blobPrefix, this.gcsAccessor);
      }
   }
}
