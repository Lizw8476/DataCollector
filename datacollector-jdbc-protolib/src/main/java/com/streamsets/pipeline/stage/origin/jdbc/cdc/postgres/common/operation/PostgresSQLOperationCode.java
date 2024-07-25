package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation;

import java.util.HashMap;
import java.util.Map;

public class PostgresSQLOperationCode {
   protected static final Map walVersionOneToCodeMap = new HashMap();
   protected static final Map walVersionTwoToCodeMap = new HashMap();

   public static WalVersionOneCode fromWalVersionOneToEnum(String code) {
      return (WalVersionOneCode)walVersionOneToCodeMap.get(code);
   }

   public static WalVersionTwoCode fromWalVersionTwoToEnum(String code) {
      return (WalVersionTwoCode)walVersionTwoToCodeMap.get(code);
   }

   public static int fromWalVersionOneToCode(String code) {
      return ((WalVersionOneCode)walVersionOneToCodeMap.get(code)).getSdcCode().getCode();
   }

   public static int fromWalVersionTwoToCode(String code) {
      return ((WalVersionTwoCode)walVersionTwoToCodeMap.get(code)).getSdcCode().getCode();
   }
}
