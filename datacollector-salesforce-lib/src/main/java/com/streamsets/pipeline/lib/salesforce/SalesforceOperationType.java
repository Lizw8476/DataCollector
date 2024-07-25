package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.operation.OperationType;

public enum SalesforceOperationType implements Label {
   INSERT(1),
   UPDATE(3),
   DELETE(2),
   UPSERT(4),
   UNDELETE(6);

   final int code;

   private SalesforceOperationType(int code) {
      this.code = code;
   }

   public String getLabel() {
      return OperationType.getLabelFromIntCode(this.code);
   }

   public int getCode() {
      return this.code;
   }

   static int convertToIntCode(String op) {
      try {
         int intOp = Integer.parseInt(op);
         switch (intOp) {
            case 1:
            case 2:
            case 3:
            case 4:
            case 6:
               return intOp;
            case 5:
            default:
               throw new UnsupportedOperationException(Utils.format("Operation code {} is not supported", new Object[]{op}));
         }
      } catch (NumberFormatException var2) {
         throw new NumberFormatException("Operation code must be a numeric value. " + var2.getMessage());
      }
   }

   // $FF: synthetic method
   private static SalesforceOperationType[] $values() {
      return new SalesforceOperationType[]{INSERT, UPDATE, DELETE, UPSERT, UNDELETE};
   }
}
