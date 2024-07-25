package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum UnReadableColumnValuesValues implements Label {
   FORWARD("Send Record to Pipeline"),
   DISCARD("Discard Record"),
   ERROR("Send Record to Error"),
   ABORT("Abort Pipeline");

   private final String label;

   private UnReadableColumnValuesValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static UnReadableColumnValuesValues[] $values() {
      return new UnReadableColumnValuesValues[]{FORWARD, DISCARD, ERROR, ABORT};
   }
}
