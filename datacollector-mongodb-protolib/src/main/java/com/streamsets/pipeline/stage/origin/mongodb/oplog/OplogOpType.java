package com.streamsets.pipeline.stage.origin.mongodb.oplog;

import com.streamsets.pipeline.api.Label;

public enum OplogOpType implements Label {
   INSERT("INSERT(i)", "i"),
   DELETE("DELETE(d)", "d"),
   UPDATE("UPDATE(u)", "u"),
   NOOP("NOOP(n)", "n"),
   CMD("CMD(c)", "c"),
   DB("DB(db)", "db");

   private final String label;
   private final String op;

   private OplogOpType(String label, String op) {
      this.label = label;
      this.op = op;
   }

   public String getLabel() {
      return this.label;
   }

   public String getOp() {
      return this.op;
   }

   public static OplogOpType getOplogTypeFromOpString(String op) {
      OplogOpType[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         OplogOpType oplogOpType = var1[var3];
         if (oplogOpType.getOp().equals(op)) {
            return oplogOpType;
         }
      }

      return null;
   }

   // $FF: synthetic method
   private static OplogOpType[] $values() {
      return new OplogOpType[]{INSERT, DELETE, UPDATE, NOOP, CMD, DB};
   }
}
