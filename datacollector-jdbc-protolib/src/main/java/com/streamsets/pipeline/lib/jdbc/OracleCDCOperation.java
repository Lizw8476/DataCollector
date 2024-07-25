package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public enum OracleCDCOperation {
   INSERT(1),
   DELETE(2),
   UPDATE(3),
   DDL(5),
   SELECT_FOR_UPDATE(25),
   COMMIT(7),
   ROLLBACK(36),
   LOB_WRITE(10),
   LOB_TRIM(11),
   LOB_ERASE(29),
   UNSUPPORTED(255),
   UNESPECIFIED(256);

   private final int code;
   private static final Map opCodeMap = new HashMap();
   public static final String OPERATION = "oracle.cdc.operation";
   private static final Map groupedOperations;
   private static final Set lobOperations;

   private OracleCDCOperation(int code) {
      this.code = code;
   }

   public static boolean isGroupable(OracleCDCOperation operationCode) {
      return groupedOperations.containsKey(operationCode);
   }

   public static boolean isGroupable(int opCode) {
      return isGroupable(fromOpCode(opCode));
   }

   public static boolean isLobOperation(int opCode) {
      return isLobOperation(fromOpCode(opCode));
   }

   public static boolean isLobOperation(OracleCDCOperation operationCode) {
      return lobOperations.contains(operationCode);
   }

   public static OracleCDCOperation fromOpCode(int opCode) {
      return (OracleCDCOperation)opCodeMap.getOrDefault(opCode, UNESPECIFIED);
   }

   public static OracleCDCOperation nextGroupItem(OracleCDCOperation operationCode) {
      return (OracleCDCOperation)groupedOperations.getOrDefault(operationCode, UNESPECIFIED);
   }

   public static OracleCDCOperation nextGroupItem(int opCode) {
      return nextGroupItem(fromOpCode(opCode));
   }

   public int getCode() {
      return this.code;
   }

   public static int convertFromOracleToSDCCode(String code) {
      try {
         int intCode = Integer.parseInt(code);
         OracleCDCOperation operationCode = fromOpCode(intCode);
         switch (operationCode) {
            case INSERT:
               return 1;
            case DELETE:
               return 2;
            case UPDATE:
            case SELECT_FOR_UPDATE:
               return 3;
            default:
               throw new UnsupportedOperationException(Utils.format("Operation code {} is not supported", new Object[]{code}));
         }
      } catch (NumberFormatException var3) {
         throw new NumberFormatException("Operation code must be a numeric value. " + var3.getMessage());
      }
   }

   // $FF: synthetic method
   private static OracleCDCOperation[] $values() {
      return new OracleCDCOperation[]{INSERT, DELETE, UPDATE, DDL, SELECT_FOR_UPDATE, COMMIT, ROLLBACK, LOB_WRITE, LOB_TRIM, LOB_ERASE, UNSUPPORTED, UNESPECIFIED};
   }

   static {
      OracleCDCOperation[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         OracleCDCOperation operationCode = var0[var2];
         opCodeMap.put(operationCode.code, operationCode);
      }

      groupedOperations = new EnumMap(OracleCDCOperation.class);
      groupedOperations.put(INSERT, UPDATE);
      groupedOperations.put(LOB_WRITE, LOB_WRITE);
      lobOperations = new HashSet();
      lobOperations.add(LOB_WRITE);
      lobOperations.add(LOB_TRIM);
      lobOperations.add(LOB_ERASE);
   }
}
