package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.operation.OperationType;

public enum JDBCOperationType implements Label {
   INSERT(1),
   UPDATE(3),
   DELETE(2);

   final int code;

   private JDBCOperationType(int code) {
      this.code = code;
   }

   public String getLabel() {
      return OperationType.getLabelFromIntCode(this.code);
   }

   public int getCode() {
      return this.code;
   }

   public static int convertToIntCode(String op) {
      try {
         int intOp = Integer.parseInt(op);
         switch (intOp) {
            case 1:
            case 2:
            case 3:
               return intOp;
            default:
               throw new UnsupportedOperationException(Utils.format("Operation code {} is not supported", new Object[]{op}));
         }
      } catch (NumberFormatException var2) {
         throw new NumberFormatException("Operation code must be a numeric value. " + var2.getMessage());
      }
   }

   // $FF: synthetic method
   private static JDBCOperationType[] $values() {
      return new JDBCOperationType[]{INSERT, UPDATE, DELETE};
   }
}
