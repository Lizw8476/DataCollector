package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Authentication implements Label {
   NONE("None"),
   PASSWORD("Password"),
   PRIVATE_KEY("Private Key");

   private final String label;

   private Authentication(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Authentication[] $values() {
      return new Authentication[]{NONE, PASSWORD, PRIVATE_KEY};
   }
}
