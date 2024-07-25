package com.streamsets.pipeline.stage.cloudstorage.executor.entity;

public class BlobObjectConfig {
   public final String bucketConfig;
   public final String objectConfig;
   public final String contentConfig;
   public final String metadataConfig;

   public BlobObjectConfig(String bucketConfig, String objectConfig, String contentConfig, String metadataConfig) {
      this.bucketConfig = bucketConfig;
      this.objectConfig = objectConfig;
      this.contentConfig = contentConfig;
      this.metadataConfig = metadataConfig;
   }
}
