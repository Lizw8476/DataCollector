package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SapHanaGroups implements Label {
   SAP_HANA("SAP HANA");

   private final String label;

   private SapHanaGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SapHanaGroups[] $values() {
      return new SapHanaGroups[]{SAP_HANA};
   }
}
