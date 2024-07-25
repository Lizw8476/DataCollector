package com.streamsets.pipeline.stage.conf.datalake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthMethodGen2 implements Label {
   OAUTH("Azure Active Directory with Service Principal"),
   SHARED_KEY("Storage Account Key");

   private final String label;

   private AuthMethodGen2(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthMethodGen2[] $values() {
      return new AuthMethodGen2[]{OAUTH, SHARED_KEY};
   }
}
