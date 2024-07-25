package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum KeyStoreLocationValues implements Label {
   Local("Local"),
   Remote("Remote");

   private final String label;

   private KeyStoreLocationValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KeyStoreLocationValues[] $values() {
      return new KeyStoreLocationValues[]{Local, Remote};
   }
}
