package com.streamsets.pipeline.stage.destination.lib;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ResponseType implements Label {
   SUCCESS_RECORDS("Successfully written records"),
   DESTINATION_RESPONSE("Response from destination system");

   private final String label;

   private ResponseType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ResponseType[] $values() {
      return new ResponseType[]{SUCCESS_RECORDS, DESTINATION_RESPONSE};
   }
}
