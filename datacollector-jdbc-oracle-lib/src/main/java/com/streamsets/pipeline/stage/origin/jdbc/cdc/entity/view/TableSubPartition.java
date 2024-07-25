package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class TableSubPartition {
   private String schema;
   private String table;
   private Long tableObject;
   private String partition;
   private String subpartition;
   private Long subpartitionObject;

   public String getSchema() {
      return this.schema;
   }

   @ColumnName("table_owner")
   public void setSchema(String schema) {
      this.schema = schema;
   }

   public String getTable() {
      return this.table;
   }

   @ColumnName("table_name")
   public void setTable(String table) {
      this.table = table;
   }

   public Long getTableObject() {
      return this.tableObject;
   }

   @ColumnName("table_object_id")
   public void setTableObject(Long object) {
      this.tableObject = object;
   }

   @ColumnName("partition_name")
   public String getPartition() {
      return this.partition;
   }

   public void setPartition(String partition) {
      this.partition = partition;
   }

   @ColumnName("subpartition_name")
   public String getSubpartition() {
      return this.subpartition;
   }

   public void setSubpartition(String subpartition) {
      this.subpartition = subpartition;
   }

   @ColumnName("subpartition_object_id")
   public Long getSubpartitionObject() {
      return this.subpartitionObject;
   }

   public void setSubpartitionObject(Long subpartitionObject) {
      this.subpartitionObject = subpartitionObject;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("schema", this.schema).append("table", this.table).append("tableObject", this.tableObject).append("partition", this.partition).append("subpartition", this.subpartition).append("subpartitionObject", this.subpartitionObject).toString();
   }
}
