package com.streamsets.pipeline.stage.destination.coap;

import com.streamsets.pipeline.api.Label;

public enum RequestType implements Label {
   CONFIRMABLE("Confirmable"),
   NONCONFIRMABLE("NonConfirmable");

   private final String label;

   private RequestType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RequestType[] $values() {
      return new RequestType[]{CONFIRMABLE, NONCONFIRMABLE};
   }
}
