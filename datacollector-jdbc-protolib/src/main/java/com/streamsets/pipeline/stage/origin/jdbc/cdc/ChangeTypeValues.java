package com.streamsets.pipeline.stage.origin.jdbc.cdc;

import com.streamsets.pipeline.api.Label;
import java.io.Serializable;

public enum ChangeTypeValues implements Label, Serializable {
   INSERT("Insert"),
   UPDATE("Update"),
   DELETE("Delete"),
   SELECT_FOR_UPDATE("Select For Update");

   private final String label;

   private ChangeTypeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ChangeTypeValues[] $values() {
      return new ChangeTypeValues[]{INSERT, UPDATE, DELETE, SELECT_FOR_UPDATE};
   }
}
