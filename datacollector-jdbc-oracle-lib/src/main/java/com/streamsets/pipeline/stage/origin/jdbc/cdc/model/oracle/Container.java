package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum Container {
   CDB(Short.valueOf((short)0)),
   PDB(Short.valueOf((short)1));

   public final Short code;

   private Container(Short code) {
      this.code = code;
   }

   public Short getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static Container[] $values() {
      return new Container[]{CDB, PDB};
   }
}
