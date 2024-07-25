package com.streamsets.pipeline.stage.common.coap;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CoapClientConnectionGroups implements Label {
   COAPCLIENT("CoAP Client");

   private final String label;

   private CoapClientConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CoapClientConnectionGroups[] $values() {
      return new CoapClientConnectionGroups[]{COAPCLIENT};
   }
}
