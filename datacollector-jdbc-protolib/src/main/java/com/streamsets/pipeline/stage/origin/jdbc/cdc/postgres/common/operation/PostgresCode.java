package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation;

public enum PostgresCode {
   INSERT(1),
   DELETE(2),
   UPDATE(3);

   private final int code;

   private PostgresCode(int code) {
      this.code = code;
   }

   public int getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static PostgresCode[] $values() {
      return new PostgresCode[]{INSERT, DELETE, UPDATE};
   }
}
