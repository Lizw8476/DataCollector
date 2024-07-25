package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation;

public enum WalVersionOneCode {
   INSERT("INSERT", PostgresCode.INSERT),
   DELETE("DELETE", PostgresCode.DELETE),
   UPDATE("UPDATE", PostgresCode.UPDATE);

   private final String walCode;
   private final PostgresCode sdcCode;

   private WalVersionOneCode(String walCode, PostgresCode sdcCode) {
      this.walCode = walCode;
      this.sdcCode = sdcCode;
      PostgresSQLOperationCode.walVersionOneToCodeMap.put(this.walCode, this);
   }

   public String getWalCode() {
      return this.walCode;
   }

   public PostgresCode getSdcCode() {
      return this.sdcCode;
   }

   // $FF: synthetic method
   private static WalVersionOneCode[] $values() {
      return new WalVersionOneCode[]{INSERT, DELETE, UPDATE};
   }
}
