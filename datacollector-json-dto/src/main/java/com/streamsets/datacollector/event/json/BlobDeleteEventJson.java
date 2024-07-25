package com.streamsets.datacollector.event.json;

public class BlobDeleteEventJson extends BlobBaseEventJson {
   private String namespace;
   private String id;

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
