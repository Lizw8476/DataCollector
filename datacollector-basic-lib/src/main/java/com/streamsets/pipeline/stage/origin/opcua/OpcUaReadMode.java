package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OpcUaReadMode implements Label {
   POLLING("Polling"),
   SUBSCRIBE("Subscribe"),
   BROWSE_NODES("Browse Nodes");

   private final String label;

   private OpcUaReadMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OpcUaReadMode[] $values() {
      return new OpcUaReadMode[]{POLLING, SUBSCRIBE, BROWSE_NODES};
   }
}
