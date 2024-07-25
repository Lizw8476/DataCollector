package com.streamsets.pipeline.stage.processor.kudulookup;

import java.util.Map;
import java.util.Objects;

public class KuduLookupKey {
   final String tableName;
   final Map columns;

   public KuduLookupKey(String tableName, Map columns) {
      this.tableName = tableName;
      this.columns = columns;
   }

   public boolean equals(Object secondObject) {
      boolean result = secondObject == this;
      if (!result && secondObject != null && secondObject.getClass() == this.getClass()) {
         KuduLookupKey secondKuduLookupKey = (KuduLookupKey)secondObject;
         result = Objects.equals(this.tableName, secondKuduLookupKey.tableName) && Objects.equals(this.columns, secondKuduLookupKey.columns);
      }

      return result;
   }

   public int hashCode() {
      return Objects.hashCode(this.tableName) ^ Objects.hashCode(this.columns);
   }
}
