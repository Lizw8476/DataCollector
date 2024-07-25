package com.streamsets.pipeline.stage.origin.jdbc.cdc;

import com.streamsets.pipeline.api.impl.Utils;
import org.apache.commons.lang3.StringUtils;

public class SchemaAndTable {
   private final String schema;
   private final String table;

   public SchemaAndTable(String schema, String table) {
      this.schema = schema;
      this.table = table;
   }

   public String getSchema() {
      return this.schema;
   }

   public String getTable() {
      return this.table;
   }

   public boolean isNotEmpty() {
      return StringUtils.isNotEmpty(this.schema) && StringUtils.isNotEmpty(this.table);
   }

   public boolean equals(Object other) {
      if (!(other instanceof SchemaAndTable)) {
         return false;
      } else {
         SchemaAndTable schemaAndTable = (SchemaAndTable)other;
         return StringUtils.equals(schemaAndTable.getSchema(), this.schema) && StringUtils.equals(schemaAndTable.getTable(), this.table);
      }
   }

   public int hashCode() {
      return this.schema.hashCode() + this.table.hashCode();
   }

   public String toString() {
      return Utils.format("Schema = '{}', Table = '{}'", new Object[]{this.schema, this.table});
   }
}
