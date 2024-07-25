package com.streamsets.pipeline.stage.destination.definitions;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.operation.OperationType;

public enum OracleOperationType implements Label {
   INSERT(1),
   UPDATE(3),
   DELETE(2),
   MERGE(8);

   final int code;

   private OracleOperationType(int code) {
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
   private static OracleOperationType[] $values() {
      return new OracleOperationType[]{INSERT, UPDATE, DELETE, MERGE};
   }
}
