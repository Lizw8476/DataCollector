package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

public enum OracleInstanceStatus {
   STARTED("STARTED", "After STARTUP NOMOUNT"),
   MOUNTED("MOUNTED", "After STARTUP MOUNT or ALTER DATABASE CLOSE"),
   OPEN("OPEN", "After STARTUP or ALTER DATABASE OPEN"),
   OPEN_MIGRATE("OPEN MIGRATE", "After ALTER DATABASE OPEN { UPGRADE | DOWNGRADE }");

   private final String code;
   private final String description;

   private OracleInstanceStatus(String code, String description) {
      this.code = code;
      this.description = description;
   }

   public String getCode() {
      return this.code;
   }

   public String getDescription() {
      return this.description;
   }

   // $FF: synthetic method
   private static OracleInstanceStatus[] $values() {
      return new OracleInstanceStatus[]{STARTED, MOUNTED, OPEN, OPEN_MIGRATE};
   }
}
