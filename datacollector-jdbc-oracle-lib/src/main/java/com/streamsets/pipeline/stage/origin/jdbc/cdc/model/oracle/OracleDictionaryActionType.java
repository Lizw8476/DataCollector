package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum OracleDictionaryActionType {
   CHANGE,
   RENAME;

   // $FF: synthetic method
   private static OracleDictionaryActionType[] $values() {
      return new OracleDictionaryActionType[]{CHANGE, RENAME};
   }
}
