package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import com.google.common.base.Objects;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class TableIdentifier {
   private String schema;
   private String name;

   public TableIdentifier(String schema, String name) {
      this.schema = schema;
      this.name = name;
   }

   public TableIdentifier(TablePartition partition) {
      this.schema = partition.getSchema();
      this.name = partition.getTable();
   }

   public TableIdentifier(TableSubPartition subpartition) {
      this.schema = subpartition.getSchema();
      this.name = subpartition.getTable();
   }

   public String getSchema() {
      return this.schema;
   }

   public void setSchema(String schema) {
      this.schema = schema;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else if (!(other instanceof TableIdentifier)) {
         return false;
      } else {
         TableIdentifier that = (TableIdentifier)other;
         return Objects.equal(this.schema, that.schema) && Objects.equal(this.name, that.name);
      }
   }

   public int hashCode() {
      return Objects.hashCode(new Object[]{this.schema, this.name});
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("schema", this.schema).append("name", this.name).toString();
   }
}
