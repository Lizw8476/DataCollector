package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import org.jdbi.v3.core.mapper.Nested;

public class TableObjectColumn {
   private TableObject table;
   private TableColumn column;

   public TableObjectColumn() {
   }

   public TableObjectColumn(TableObject table, TableColumn column) {
      this();
      this.table = table;
      this.column = column;
   }

   public TableObject getTable() {
      return this.table;
   }

   @Nested
   public void setTable(TableObject table) {
      this.table = table;
   }

   public TableColumn getColumn() {
      return this.column;
   }

   @Nested
   public void setColumn(TableColumn column) {
      this.column = column;
   }
}
