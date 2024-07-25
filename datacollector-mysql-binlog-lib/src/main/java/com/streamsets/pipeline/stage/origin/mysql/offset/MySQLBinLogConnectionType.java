package com.streamsets.pipeline.stage.origin.mysql.offset;

public enum MySQLBinLogConnectionType {
   FOR_METADATA,
   FOR_DATA,
   UNKNOWN;

   // $FF: synthetic method
   private static MySQLBinLogConnectionType[] $values() {
      return new MySQLBinLogConnectionType[]{FOR_METADATA, FOR_DATA, UNKNOWN};
   }
}
