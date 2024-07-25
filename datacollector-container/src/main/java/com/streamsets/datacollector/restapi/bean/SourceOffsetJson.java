package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.datacollector.runner.production.SourceOffset;
import java.util.Map;

public class SourceOffsetJson {
   private final SourceOffset sourceOffset;

   public SourceOffsetJson() {
      this.sourceOffset = new SourceOffset();
   }

   public SourceOffsetJson(SourceOffset sourceOffset) {
      this.sourceOffset = sourceOffset;
   }

   public SourceOffsetJson(int version, Map offsets) {
      this.sourceOffset = new SourceOffset(version, offsets);
   }

   @JsonIgnore
   public String getOffset() {
      return this.sourceOffset.getOffset();
   }

   public void setOffset(String offset) {
      this.sourceOffset.setOffset(offset);
   }

   public int getVersion() {
      return this.sourceOffset.getVersion();
   }

   public void setVersion(int version) {
      this.sourceOffset.setVersion(version);
   }

   public Map<String, String> getOffsets() {
      return this.sourceOffset.getOffsets();
   }

   public void setOffsets(Map<String, String> offsets) {
      this.sourceOffset.setOffsets(offsets);
   }

   @JsonIgnore
   public SourceOffset getSourceOffset() {
      return this.sourceOffset;
   }
}
