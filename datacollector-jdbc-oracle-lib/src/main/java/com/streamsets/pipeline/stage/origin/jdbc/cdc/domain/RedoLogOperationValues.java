package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum RedoLogOperationValues implements Label {
   Insert("Insert", (short)1),
   Update("Update", (short)3),
   Delete("Delete", (short)2);

   private final String label;
   private final short code;

   private RedoLogOperationValues(String label, short code) {
      this.label = label;
      this.code = code;
   }

   public String getLabel() {
      return this.label;
   }

   public short getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static RedoLogOperationValues[] $values() {
      return new RedoLogOperationValues[]{Insert, Update, Delete};
   }
}
