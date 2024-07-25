package com.streamsets.service.generator;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{DATA_FORMAT};
   }
}
