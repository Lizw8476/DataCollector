package com.streamsets.pipeline.stage.executor;

import com.streamsets.pipeline.api.ErrorCode;

public enum DatabricksErrors implements ErrorCode {
   DATABRICKS_00("Account name should be a Fully Qualified Domain Name (FQDN)");

   private final String msg;

   private DatabricksErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static DatabricksErrors[] $values() {
      return new DatabricksErrors[]{DATABRICKS_00};
   }
}
