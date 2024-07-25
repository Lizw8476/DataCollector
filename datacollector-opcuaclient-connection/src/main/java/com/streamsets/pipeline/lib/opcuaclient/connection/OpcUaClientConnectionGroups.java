package com.streamsets.pipeline.lib.opcuaclient.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OpcUaClientConnectionGroups implements Label {
   OPC_UA("OPC UA"),
   SECURITY("Security");

   private final String label;

   private OpcUaClientConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OpcUaClientConnectionGroups[] $values() {
      return new OpcUaClientConnectionGroups[]{OPC_UA, SECURITY};
   }
}
