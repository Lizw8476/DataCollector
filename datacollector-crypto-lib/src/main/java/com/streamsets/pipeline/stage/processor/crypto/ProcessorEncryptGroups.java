package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ProcessorEncryptGroups implements Label {
   ACTION("Action"),
   PROVIDER("Key Provider");

   private String label;

   private ProcessorEncryptGroups(String name) {
      this.label = name;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ProcessorEncryptGroups[] $values() {
      return new ProcessorEncryptGroups[]{ACTION, PROVIDER};
   }
}
