package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerRecord {
   private final TableObject table;
   private final LogMinerContent row;
   private String qualifier;

   public LogMinerRecord(TableObject table, LogMinerContent row) {
      this.table = table;
      this.row = row;
      this.qualify();
   }

   public void qualify() {
      this.qualifier = String.format("%s\"%s", this.row.getTableName(), this.row.getRowId());
   }

   public TableObject getTable() {
      return this.table;
   }

   public LogMinerContent getRow() {
      return this.row;
   }

   public String getQualifier() {
      return this.qualifier;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("table", this.table).append("row", this.row).append("qualifier", this.qualifier).toString();
   }
}
