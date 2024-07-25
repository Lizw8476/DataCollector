package com.streamsets.datacollector.event.dto;

public class BlobStoreEvent extends BlobBaseEvent {
   private String namespace;
   private String id;
   private long version;
   private String content;

   public BlobStoreEvent() {
   }

   public BlobStoreEvent(String namespace, String id, long version, String content) {
      this.namespace = namespace;
      this.id = id;
      this.version = version;
      this.content = content;
   }

   public String getNamespace() {
      return this.namespace;
   }

   public void setNamespace(String namespace) {
      this.namespace = namespace;
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public long getVersion() {
      return this.version;
   }

   public void setVersion(long version) {
      this.version = version;
   }

   public String getContent() {
      return this.content;
   }

   public void setContent(String content) {
      this.content = content;
   }
}
