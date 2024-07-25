package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum NodeIdFetchMode implements Label {
   MANUAL("Manual"),
   FILE("File"),
   BROWSE("Browse");

   private final String label;

   private NodeIdFetchMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static NodeIdFetchMode[] $values() {
      return new NodeIdFetchMode[]{MANUAL, FILE, BROWSE};
   }
}
