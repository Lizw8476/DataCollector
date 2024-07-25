package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class TablePartition {
   private String schema;
   private String table;
   private Long tableObject;
   private String partition;
   private Long partitionObject;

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

   @ColumnName("table_object_id")
   public Long getTableObject() {
      return this.tableObject;
   }

   public void setTableObject(Long tableObject) {
      this.tableObject = tableObject;
   }

   @ColumnName("partition_name")
   public String getPartition() {
      return this.partition;
   }

   public void setPartition(String partition) {
      this.partition = partition;
   }

   public Long getPartitionObject() {
      return this.partitionObject;
   }

   @ColumnName("partition_object_id")
   public void setPartitionObject(Long partitionObject) {
      this.partitionObject = partitionObject;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("schema", this.schema).append("table", this.table).append("tableObject", this.tableObject).append("partition", this.partition).append("partitionObject", this.partitionObject).toString();
   }
}
