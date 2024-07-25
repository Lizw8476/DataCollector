package com.streamsets.pipeline.api;

public class BlobStoreDef {
   private String namespace;
   private String id;
   private long version;

   public BlobStoreDef(String namespace, String id, long version) {
      this.namespace = namespace;
      this.id = id;
      this.version = version;
   }

   public BlobStoreDef(String namespace, String id) {
      this.namespace = namespace;
      this.id = id;
   }

   public String getNamespace() {
      return this.namespace;
   }

   public String getId() {
      return this.id;
   }

   public long getVersion() {
      return this.version;
   }

   public void setVersion(long version) {
      this.version = version;
   }
}
