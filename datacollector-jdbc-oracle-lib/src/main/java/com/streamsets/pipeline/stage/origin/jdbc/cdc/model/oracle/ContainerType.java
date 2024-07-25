package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum ContainerType {
   CDB(0),
   ROOT(1),
   PDB(2);

   public final int code;

   private ContainerType(int code) {
      this.code = code;
   }

   public int getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static ContainerType[] $values() {
      return new ContainerType[]{CDB, ROOT, PDB};
   }
}
