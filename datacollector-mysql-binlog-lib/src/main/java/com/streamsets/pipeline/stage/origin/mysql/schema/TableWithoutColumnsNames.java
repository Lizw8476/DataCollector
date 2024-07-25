package com.streamsets.pipeline.stage.origin.mysql.schema;

public class TableWithoutColumnsNames implements Table {
   private final String database;
   private final String name;

   public TableWithoutColumnsNames(String database, String name) {
      this.database = database;
      this.name = name;
   }

   public Column getColumn(int position) {
      return new Column(String.format("col_%d", position), MysqlType.TEXT);
   }

   public String getDatabase() {
      return this.database;
   }

   public String getName() {
      return this.name;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder("TableWithoutColumnsNames{");
      sb.append("database='").append(this.database).append('\'');
      sb.append(", name='").append(this.name).append('\'');
      sb.append('}');
      return sb.toString();
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (!(o instanceof TableWithoutColumnsNames)) {
         return false;
      } else {
         TableWithoutColumnsNames that = (TableWithoutColumnsNames)o;
         if (this.database != null) {
            if (this.database.equals(that.database)) {
               return this.name != null ? this.name.equals(that.name) : that.name == null;
            }
         } else if (that.database == null) {
            return this.name != null ? this.name.equals(that.name) : that.name == null;
         }

         return false;
      }
   }

   public int hashCode() {
      int result = this.database != null ? this.database.hashCode() : 0;
      result = 31 * result + (this.name != null ? this.name.hashCode() : 0);
      return result;
   }
}
