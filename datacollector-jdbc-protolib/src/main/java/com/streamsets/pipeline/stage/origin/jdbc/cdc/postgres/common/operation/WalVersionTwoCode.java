package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation;

public enum WalVersionTwoCode {
   BEGIN("B", null, null),
   COMMIT("C", null, null),
   INSERT("I", WalVersionOneCode.INSERT.getWalCode(), PostgresCode.INSERT),
   DELETE("D", WalVersionOneCode.DELETE.getWalCode(), PostgresCode.DELETE),
   UPDATE("U", WalVersionOneCode.UPDATE.getWalCode(), PostgresCode.UPDATE);

   public final String walCode;
   public final String walName;
   public final PostgresCode sdcCode;

   private WalVersionTwoCode(String walCode, String walName, PostgresCode sdcCode) {
      this.walCode = walCode;
      this.walName = walName;
      this.sdcCode = sdcCode;
      PostgresSQLOperationCode.walVersionTwoToCodeMap.put(this.walCode, this);
   }

   public String getWalCode() {
      return this.walCode;
   }

   public PostgresCode getSdcCode() {
      return this.sdcCode;
   }

   // $FF: synthetic method
   private static WalVersionTwoCode[] $values() {
      return new WalVersionTwoCode[]{BEGIN, COMMIT, INSERT, DELETE, UPDATE};
   }
}
