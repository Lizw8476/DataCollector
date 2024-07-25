package com.streamsets.pipeline.stage.origin.mysql.schema;

import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyMetaData;
import java.util.List;

public class TableImpl implements Table {
   private final String database;
   private final String name;
   private final List columns;
   PrimaryKeyMetaData primaryKeyMetaData;

   public TableImpl(String database, String name, List columns) {
      this.database = database;
      this.name = name;
      this.columns = columns;
      this.primaryKeyMetaData = null;
   }

   public Column getColumn(int position) {
      return (Column)this.columns.get(position);
   }

   public Integer getNumberOfColumns() {
      return this.columns.size();
   }

   public String getDatabase() {
      return this.database;
   }

   public String getName() {
      return this.name;
   }

   public void setPrimaryKeyMetaData(PrimaryKeyMetaData primaryKeyMetaData) {
      this.primaryKeyMetaData = primaryKeyMetaData;
   }

   public PrimaryKeyMetaData getPrimaryKeyMetaData() {
      return this.primaryKeyMetaData;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder("Table{");
      sb.append("columns=").append(this.columns);
      sb.append(", database='").append(this.database).append('\'');
      sb.append(", name='").append(this.name).append('\'');
      sb.append('}');
      return sb.toString();
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (!(o instanceof TableImpl)) {
         return false;
      } else {
         TableImpl table;
         label40: {
            table = (TableImpl)o;
            if (this.database != null) {
               if (this.database.equals(table.database)) {
                  break label40;
               }
            } else if (table.database == null) {
               break label40;
            }

            return false;
         }

         if (this.name != null) {
            if (this.name.equals(table.name)) {
               return this.columns != null ? this.columns.equals(table.columns) : table.columns == null;
            }
         } else if (table.name == null) {
            return this.columns != null ? this.columns.equals(table.columns) : table.columns == null;
         }

         return false;
      }
   }

   public int hashCode() {
      int result = this.database != null ? this.database.hashCode() : 0;
      result = 31 * result + (this.name != null ? this.name.hashCode() : 0);
      result = 31 * result + (this.columns != null ? this.columns.hashCode() : 0);
      return result;
   }
}
