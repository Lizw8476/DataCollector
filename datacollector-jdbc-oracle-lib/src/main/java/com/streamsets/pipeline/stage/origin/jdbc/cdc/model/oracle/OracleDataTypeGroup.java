package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum OracleDataTypeGroup {
   BIG,
   CALENDAR,
   CHARACTER,
   INTERVAL,
   JSON,
   LARGE,
   NUMERIC,
   SPATIAL,
   URI,
   XML;

   // $FF: synthetic method
   private static OracleDataTypeGroup[] $values() {
      return new OracleDataTypeGroup[]{BIG, CALENDAR, CHARACTER, INTERVAL, JSON, LARGE, NUMERIC, SPATIAL, URI, XML};
   }
}
