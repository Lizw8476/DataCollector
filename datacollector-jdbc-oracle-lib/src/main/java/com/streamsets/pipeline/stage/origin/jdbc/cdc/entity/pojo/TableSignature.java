package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import java.util.Objects;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class TableSignature {
   private final String schema;
   private final String table;

   public TableSignature(String schema, String table) {
      this.schema = schema;
      this.table = table;
   }

   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else if (that != null && this.getClass() == that.getClass()) {
         TableSignature objectTable = (TableSignature)that;
         return Objects.equals(this.schema, objectTable.schema) && Objects.equals(this.table, objectTable.table);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.schema, this.table});
   }

   public String getSchema() {
      return this.schema;
   }

   public String getTable() {
      return this.table;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("schema", this.schema).append("table", this.table).toString();
   }
}
