package com.streamsets.pipeline.lib.jdbc;

import java.util.Objects;

public class SchemaAndTable {
   private final String schemaName;
   private final String tableName;

   public SchemaAndTable(String schemaName, String tableName) {
      this.schemaName = schemaName;
      this.tableName = tableName;
   }

   public String getSchemaName() {
      return this.schemaName;
   }

   public String getTableName() {
      return this.tableName;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         SchemaAndTable that = (SchemaAndTable)o;
         return this.schemaName.equals(that.schemaName) && this.tableName.equals(that.tableName);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.schemaName, this.tableName});
   }
}
