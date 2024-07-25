package com.streamsets.pipeline.stage.origin.mysql.schema;

import java.util.Objects;

public class DatabaseAndTable {
   private final String database;
   private final String table;
   private final long tableId;

   public DatabaseAndTable(String database, String table, long tableId) {
      this.database = database;
      this.table = table;
      this.tableId = tableId;
   }

   public String getDatabase() {
      return this.database;
   }

   public String getTable() {
      return this.table;
   }

   public long getTableId() {
      return this.tableId;
   }

   public String toString() {
      return "DatabaseAndTable" + "{" + "database=" + "'" + this.database + "'" + " - " + "table=" + "'" + this.table + "'" + " - " + "id=" + "'" + this.tableId + "'" + '}';
   }

   public boolean equals(Object object) {
      if (this == object) {
         return true;
      } else if (object != null && object instanceof DatabaseAndTable) {
         DatabaseAndTable that = (DatabaseAndTable)object;
         return Objects.equals(this.database, that.database) && Objects.equals(this.table, that.table) && Objects.equals(this.tableId, that.tableId);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.getDatabase(), this.getTable(), this.getTableId()});
   }
}
