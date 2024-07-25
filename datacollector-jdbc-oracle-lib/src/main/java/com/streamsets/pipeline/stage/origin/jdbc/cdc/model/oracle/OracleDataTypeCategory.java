package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum OracleDataTypeCategory {
   ANSI,
   ANY,
   BUILT_IN,
   ROWID,
   SPATIAL,
   SUPPLIED,
   XML;

   // $FF: synthetic method
   private static OracleDataTypeCategory[] $values() {
      return new OracleDataTypeCategory[]{ANSI, ANY, BUILT_IN, ROWID, SPATIAL, SUPPLIED, XML};
   }
}
