package com.streamsets.pipeline.stage.processor.kaitai;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   KAITAI_STRUCT("Kaitai Struct");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{KAITAI_STRUCT};
   }
}
