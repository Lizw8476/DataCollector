package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.Label;

public enum UnsupportedFieldTypeValues implements Label {
   SEND_TO_PIPELINE("Send Record to Pipeline"),
   TO_ERROR("Send Record To Error"),
   DISCARD("Discard Record");

   private final String label;

   private UnsupportedFieldTypeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static UnsupportedFieldTypeValues[] $values() {
      return new UnsupportedFieldTypeValues[]{SEND_TO_PIPELINE, TO_ERROR, DISCARD};
   }
}
