package com.streamsets.pipeline.stage.destination.kudu;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.lib.operation.OperationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum KuduOperationType implements Label {
   INSERT(1),
   UPSERT(4),
   UPDATE(3),
   DELETE(2);

   final int code;
   private static final Logger LOG = LoggerFactory.getLogger(KuduTarget.class);

   private KuduOperationType(int code) {
      this.code = code;
   }

   public String getLabel() {
      return OperationType.getLabelFromIntCode(this.code);
   }

   static int convertToIntCode(String op) {
      try {
         int intOp = Integer.parseInt(op);
         KuduOperationType[] var2 = values();
         int var3 = var2.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            KuduOperationType type = var2[var4];
            if (type.code == intOp) {
               return type.code;
            }
         }

         LOG.error("Unsupported operation by Kudu Destination: Operation Code {}", op);
         return -1;
      } catch (NumberFormatException var6) {
         throw new NumberFormatException("Operation code must be numeric value. " + var6.getMessage());
      }
   }

   // $FF: synthetic method
   private static KuduOperationType[] $values() {
      return new KuduOperationType[]{INSERT, UPSERT, UPDATE, DELETE};
   }
}
