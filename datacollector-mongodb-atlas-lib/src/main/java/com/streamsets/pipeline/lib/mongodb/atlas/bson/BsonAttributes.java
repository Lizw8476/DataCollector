package com.streamsets.pipeline.lib.mongodb.atlas.bson;

import com.streamsets.pipeline.api.Label;
import java.util.HashMap;
import java.util.Objects;

public enum BsonAttributes implements Label {
   DATATYPE("bsonType"),
   SECONDS("seconds"),
   ORDINAL("ordinal"),
   TIMESTAMP("timestamp"),
   DATE("date"),
   OPTIONS("options"),
   NAMESPACE("namespace"),
   DATABASE("database"),
   COLLECTION("collection"),
   ID("id");

   public final String label;
   private static final HashMap labelToItem = new HashMap();

   private BsonAttributes(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public BsonAttributes itemFromLabel(String label) {
      return !Objects.isNull(label) && !label.isEmpty() ? (BsonAttributes)labelToItem.get(label.toLowerCase()) : null;
   }

   // $FF: synthetic method
   private static BsonAttributes[] $values() {
      return new BsonAttributes[]{DATATYPE, SECONDS, ORDINAL, TIMESTAMP, DATE, OPTIONS, NAMESPACE, DATABASE, COLLECTION, ID};
   }

   static {
      BsonAttributes[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         BsonAttributes bsonAttributes = var0[var2];
         labelToItem.put(bsonAttributes.getLabel().toLowerCase(), bsonAttributes);
      }

   }
}
