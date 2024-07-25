package com.streamsets.pipeline.stage.origin.lib;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FlowFileVersion implements Label {
   FLOWFILE_V3("FlowFile V3"),
   FLOWFILE_V2("FlowFile V2"),
   FLOWFILE_V1("FlowFile V1");

   private final String label;

   private FlowFileVersion(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FlowFileVersion[] $values() {
      return new FlowFileVersion[]{FLOWFILE_V3, FLOWFILE_V2, FLOWFILE_V1};
   }
}
