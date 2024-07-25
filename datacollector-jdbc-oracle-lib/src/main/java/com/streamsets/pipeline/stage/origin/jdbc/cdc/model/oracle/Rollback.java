package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum Rollback {
   NOT(Short.valueOf((short)0)),
   YES(Short.valueOf((short)1));

   public final Short value;

   private Rollback(Short value) {
      this.value = value;
   }

   public Short getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static Rollback[] $values() {
      return new Rollback[]{NOT, YES};
   }
}
