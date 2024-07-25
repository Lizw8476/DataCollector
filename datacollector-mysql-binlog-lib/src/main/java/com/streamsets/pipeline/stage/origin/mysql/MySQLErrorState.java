package com.streamsets.pipeline.stage.origin.mysql;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum MySQLErrorState implements ErrorCode {
   MYSQL_HY000("HY000", "General error");

   private final String code;
   private final String message;

   private MySQLErrorState(String code, String message) {
      this.code = code;
      this.message = message;
   }

   public String getCode() {
      return this.code;
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static MySQLErrorState[] $values() {
      return new MySQLErrorState[]{MYSQL_HY000};
   }
}
