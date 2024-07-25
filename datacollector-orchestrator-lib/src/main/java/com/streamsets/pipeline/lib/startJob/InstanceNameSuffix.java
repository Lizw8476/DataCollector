package com.streamsets.pipeline.lib.startJob;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum InstanceNameSuffix implements Label {
   COUNTER("Counter"),
   TIME_STAMP("Timestamp"),
   PARAM_VALUE("Parameter Value");

   private final String label;

   private InstanceNameSuffix(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static InstanceNameSuffix[] $values() {
      return new InstanceNameSuffix[]{COUNTER, TIME_STAMP, PARAM_VALUE};
   }
}
