package com.streamsets.datacollector.event.json;

public class BlobDeleteVersionEventJson extends BlobDeleteEventJson {
   private long version;

   public long getVersion() {
      return this.version;
   }

   public void setVersion(long version) {
      this.version = version;
   }
}
