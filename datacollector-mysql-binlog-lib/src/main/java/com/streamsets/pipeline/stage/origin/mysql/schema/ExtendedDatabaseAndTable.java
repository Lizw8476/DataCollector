package com.streamsets.pipeline.stage.origin.mysql.schema;

import com.github.shyiko.mysql.binlog.event.TableMapEventData;

public class ExtendedDatabaseAndTable extends DatabaseAndTable {
   private final TableMapEventData tableMapEventData;

   public ExtendedDatabaseAndTable(String database, String table, long tableId, TableMapEventData tableMapEventData) {
      super(database, table, tableId);
      this.tableMapEventData = tableMapEventData;
   }

   public ExtendedDatabaseAndTable(DatabaseAndTable databaseAndTable, TableMapEventData tableMapEventData) {
      this(databaseAndTable.getDatabase(), databaseAndTable.getTable(), databaseAndTable.getTableId(), tableMapEventData);
   }

   public TableMapEventData getTableMapEventData() {
      return this.tableMapEventData;
   }
}
