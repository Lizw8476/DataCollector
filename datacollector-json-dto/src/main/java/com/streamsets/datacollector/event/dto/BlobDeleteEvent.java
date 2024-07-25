package com.streamsets.datacollector.event.dto;

public class BlobDeleteEvent extends BlobBaseEvent {
   private String namespace;
   private String id;

   public BlobDeleteEvent() {
   }

   public BlobDeleteEvent(String namespace, String id) {
      this.namespace = namespace;
      this.id = id;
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
}
