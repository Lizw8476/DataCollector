package com.streamsets.pipeline.stage.cloudstorage.executor.entity;

import java.util.HashMap;
import java.util.Map;

public class BlobObject {
   private final String bucket;
   private final String object;
   private final Map metadata;
   private final String content;

   public BlobObject(String bucket, String object, Map metadata) {
      this(bucket, object, null, metadata);
   }

   public BlobObject(String bucket, String object, String content, Map metadata) {
      this.metadata = new HashMap();
      this.bucket = bucket;
      this.object = object;
      this.content = content;
      if (metadata != null) {
         this.metadata.putAll(metadata);
      }

   }

   public String getBucket() {
      return this.bucket;
   }

   public String getObject() {
      return this.object;
   }

   public Map getMetadata() {
      return this.metadata;
   }

   public String getContent() {
      return this.content;
   }

   public String toString() {
      return "GCS Object Blob {bucket='" + this.bucket + '\'' + ", object='" + this.object + '\'' + '}';
   }
}
