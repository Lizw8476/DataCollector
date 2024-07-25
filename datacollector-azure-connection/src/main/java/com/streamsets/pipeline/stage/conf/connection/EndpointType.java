package com.streamsets.pipeline.stage.conf.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum EndpointType implements Label {
   ID("Tenant ID"),
   URL("URL");

   private final String label;

   private EndpointType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EndpointType[] $values() {
      return new EndpointType[]{ID, URL};
   }
}
