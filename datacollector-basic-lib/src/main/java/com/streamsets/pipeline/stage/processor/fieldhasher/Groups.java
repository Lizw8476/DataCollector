package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   FIELD_HASHING("Hash Field"),
   RECORD_HASHING("Hash Record");

   String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FIELD_HASHING, RECORD_HASHING};
   }
}
