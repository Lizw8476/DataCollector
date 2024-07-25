package com.streamsets.datacollector.event.dto;

public class BlobDeleteVersionEvent extends BlobDeleteEvent {
   private long version;

   public BlobDeleteVersionEvent() {
   }

   public BlobDeleteVersionEvent(String namespace, String id, long version) {
      super(namespace, id);
      this.version = version;
   }

   public long getVersion() {
      return this.version;
   }

   public void setVersion(long version) {
      this.version = version;
   }
}
