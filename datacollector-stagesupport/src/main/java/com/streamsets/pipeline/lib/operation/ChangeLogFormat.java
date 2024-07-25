package com.streamsets.pipeline.lib.operation;

import com.streamsets.pipeline.api.Label;

public enum ChangeLogFormat implements Label {
   NONE("None"),
   MSSQL("Microsoft SQL Server"),
   OracleCDC("Oracle CDC Client"),
   MySQLBinLog("MySQL Binary Log"),
   MongoDBOpLog("MongoDB Oplog");

   private final String label;

   private ChangeLogFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ChangeLogFormat[] $values() {
      return new ChangeLogFormat[]{NONE, MSSQL, OracleCDC, MySQLBinLog, MongoDBOpLog};
   }
}
