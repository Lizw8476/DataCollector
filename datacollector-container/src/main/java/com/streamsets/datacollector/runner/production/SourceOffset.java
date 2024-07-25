package com.streamsets.datacollector.runner.production;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.Map;

public class SourceOffset {
   public static final int CURRENT_VERSION = 2;
   private int version;
   private String offset;
   private Map<String, String> offsets;

   public SourceOffset() {
   }

   public SourceOffset(int version, Map<String, String> offsets) {
      this.version = version;
      this.offsets = offsets;
   }

   public int getVersion() {
      return this.version;
   }

   public void setVersion(int version) {
      this.version = version;
   }

   @JsonIgnore
   public String getOffset() {
      return this.offset;
   }

   public void setOffset(String offset) {
      this.offset = offset;
   }

   public Map<String, String> getOffsets() {
      return this.offsets;
   }

   public void setOffsets(Map<String, String> offsets) {
      this.offsets = offsets;
   }
}
