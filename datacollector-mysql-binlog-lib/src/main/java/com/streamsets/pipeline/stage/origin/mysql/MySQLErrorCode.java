package com.streamsets.pipeline.stage.origin.mysql;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum MySQLErrorCode implements ErrorCode {
   MYSQL_1236(MySQLErrorState.MYSQL_HY000, "1236", "Got fatal error from master when reading data from binary log");

   private final MySQLErrorState state;
   private final String code;
   private final String message;
   private final int mysqlCode;

   private MySQLErrorCode(MySQLErrorState state, String code, String message) {
      this.state = state;
      this.code = code;
      this.message = message;
      this.mysqlCode = Integer.parseInt(code);
   }

   public MySQLErrorState getState() {
      return this.state;
   }

   public String getCode() {
      return this.code;
   }

   public String getMessage() {
      return this.message;
   }

   public int getMysqlCode() {
      return this.mysqlCode;
   }

   public boolean same(String state, int code, String message) {
      return state.equals(this.state.getCode()) && code == this.mysqlCode && message.contains(this.message);
   }

   // $FF: synthetic method
   private static MySQLErrorCode[] $values() {
      return new MySQLErrorCode[]{MYSQL_1236};
   }
}
