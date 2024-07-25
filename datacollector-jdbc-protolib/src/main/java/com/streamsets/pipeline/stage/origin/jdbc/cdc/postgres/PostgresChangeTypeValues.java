package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.Label;
import java.io.Serializable;

public enum PostgresChangeTypeValues implements Label, Serializable {
   INSERT("insert"),
   UPDATE("update"),
   DELETE("delete");

   private final String label;

   private PostgresChangeTypeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PostgresChangeTypeValues[] $values() {
      return new PostgresChangeTypeValues[]{INSERT, UPDATE, DELETE};
   }
}
