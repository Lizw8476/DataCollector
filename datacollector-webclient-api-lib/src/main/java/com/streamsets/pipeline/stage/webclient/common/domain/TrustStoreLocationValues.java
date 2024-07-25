package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TrustStoreLocationValues implements Label {
   Local("Local"),
   Remote("Remote");

   private final String label;

   private TrustStoreLocationValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TrustStoreLocationValues[] $values() {
      return new TrustStoreLocationValues[]{Local, Remote};
   }
}
