package com.streamsets.pipeline.stage.origin.mongodb.atlas.cdc;

import com.streamsets.pipeline.api.Label;

public enum CDCOpType implements Label {
   INSERT("INSERT(i)", "i", "insert"),
   DELETE("DELETE(d)", "d", "delete"),
   UPDATE("UPDATE(u)", "u", "update");

   private final String label;
   private final String oplogOp;
   private final String streamOp;

   private CDCOpType(String label, String oplogOp, String streamOp) {
      this.label = label;
      this.oplogOp = oplogOp;
      this.streamOp = streamOp;
   }

   public String getLabel() {
      return this.label;
   }

   public String getOplogOp() {
      return this.oplogOp;
   }

   public String getStreamOp() {
      return this.streamOp;
   }

   public static CDCOpType getTypeFromOplogOp(String op) {
      CDCOpType selectedType = null;
      CDCOpType[] var2 = values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         CDCOpType CDCOpType = var2[var4];
         if (CDCOpType.getOplogOp() != null && CDCOpType.getOplogOp().equals(op)) {
            selectedType = CDCOpType;
            break;
         }
      }

      return selectedType;
   }

   public static CDCOpType getTypeFromStreamOp(String op) {
      CDCOpType selectedType = null;
      CDCOpType[] var2 = values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         CDCOpType CDCOpType = var2[var4];
         if (CDCOpType.getStreamOp() != null && CDCOpType.getStreamOp().equals(op)) {
            selectedType = CDCOpType;
            break;
         }
      }

      return selectedType;
   }

   // $FF: synthetic method
   private static CDCOpType[] $values() {
      return new CDCOpType[]{INSERT, DELETE, UPDATE};
   }
}
