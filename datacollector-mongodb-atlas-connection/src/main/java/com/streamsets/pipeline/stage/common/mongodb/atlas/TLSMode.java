package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TLSMode implements Label {
   NONE("None"),
   ATLAS("Atlas / System CA"),
   SERVER_VALIDATION("Server Validation (1 way TLS)"),
   SERVER_AND_CLIENT_VALIDATION("Server and Client Validation (2 way TLS)");

   private final String label;

   private TLSMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TLSMode[] $values() {
      return new TLSMode[]{NONE, ATLAS, SERVER_VALIDATION, SERVER_AND_CLIENT_VALIDATION};
   }
}
