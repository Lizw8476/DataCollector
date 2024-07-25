package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TablePrimaryKeyColumn;
import org.jdbi.v3.core.mapper.Nested;

public class TableObjectPrimaryKeyColumn {
   private TableObject table;
   private TablePrimaryKeyColumn column;

   public TableObjectPrimaryKeyColumn() {
   }

   public TableObjectPrimaryKeyColumn(TableObject table, TablePrimaryKeyColumn column) {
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

   public TablePrimaryKeyColumn getColumn() {
      return this.column;
   }

   @Nested
   public void setColumn(TablePrimaryKeyColumn column) {
      this.column = column;
   }
}
