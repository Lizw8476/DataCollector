package com.streamsets.datacollector.client.model;

import java.util.Map;

public class SourceOffsetJson {
   private int version;
   private Map<String, String> offsets;

   public int getVersion() {
      return this.version;
   }

   public void setVersion(int version) {
      this.version = version;
   }

   public Map<String, String> getOffsets() {
      return this.offsets;
   }

   public void setOffsets(Map<String, String> offsets) {
      this.offsets = offsets;
   }
}
