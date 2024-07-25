package com.streamsets.pipeline.stage.origin.cdc.maprdb;

import com.streamsets.pipeline.api.ErrorCode;

public enum MaprDBCDCErrors implements ErrorCode {
   MAPRDB_01("Unexpected change data reader flow"),
   MAPRDB_02("Unknown field type {}"),
   MAPRDB_03("Poll loop failed: {}"),
   MAPRDB_04("Unsupported change record ID type {}. Expected STRING or BINARY");

   private final String msg;

   private MaprDBCDCErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static MaprDBCDCErrors[] $values() {
      return new MaprDBCDCErrors[]{MAPRDB_01, MAPRDB_02, MAPRDB_03, MAPRDB_04};
   }
}
