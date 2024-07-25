package com.streamsets.pipeline;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class ClusterSourceOffsetJson {
   private final String offset;
   private final String version;

   @JsonCreator
   public ClusterSourceOffsetJson(@JsonProperty("offset") String offset, @JsonProperty("version") String version) {
      this.offset = offset;
      this.version = version;
   }

   public String getOffset() {
      return this.offset;
   }

   public String getVersion() {
      return this.version;
   }
}
