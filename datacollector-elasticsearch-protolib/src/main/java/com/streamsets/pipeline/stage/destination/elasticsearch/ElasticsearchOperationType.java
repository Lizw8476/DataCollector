package com.streamsets.pipeline.stage.destination.elasticsearch;

import com.streamsets.pipeline.api.Label;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum ElasticsearchOperationType implements Label {
   INDEX(4),
   CREATE(1),
   UPDATE(3),
   DELETE(2),
   MERGE(8);

   final int code;
   private static final Logger LOG = LoggerFactory.getLogger(ElasticsearchTarget.class);

   private ElasticsearchOperationType(int code) {
      this.code = code;
   }

   public String getLabel() {
      switch (this.code) {
         case 1:
            return "CREATE";
         case 2:
            return "DELETE";
         case 3:
            return "UPDATE";
         case 4:
            return "INDEX";
         case 5:
         case 6:
         case 7:
         default:
            return null;
         case 8:
            return "UPDATE with doc_as_upsert";
      }
   }

   static int convertToIntCode(String op) {
      try {
         int intOp = Integer.parseInt(op);
         ElasticsearchOperationType[] var2 = values();
         int var3 = var2.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            ElasticsearchOperationType type = var2[var4];
            if (type.code == intOp) {
               return type.code;
            }
         }

         LOG.error("Unsupported operation by Elasticsearch Destination: Operation Code {}", op);
         return -1;
      } catch (NumberFormatException var6) {
         throw new NumberFormatException("Operation code must be numeric value. " + var6.getMessage());
      }
   }

   // $FF: synthetic method
   private static ElasticsearchOperationType[] $values() {
      return new ElasticsearchOperationType[]{INDEX, CREATE, UPDATE, DELETE, MERGE};
   }
}
