package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import java.util.List;
import java.util.stream.Collectors;

public class TableDef {
   private String database;
   private String schema;
   private String name;
   private List columns;
   private List columnNames;
   private List primaryKeys;
   private boolean caseInsensitive;
   private boolean exists;

   public String getDatabase() {
      return this.database;
   }

   public TableDef setDatabase(String database) {
      this.database = database;
      return this;
   }

   public String getSchema() {
      return this.schema;
   }

   public TableDef setSchema(String schema) {
      this.schema = schema;
      return this;
   }

   public String getName() {
      return this.name;
   }

   public TableDef setName(String name) {
      this.name = name;
      return this;
   }

   public TableDef setUpperCaseSchema(boolean caseInsensitive) {
      this.caseInsensitive = caseInsensitive;
      return this;
   }

   public boolean isCaseInsensitive() {
      return this.caseInsensitive;
   }

   public boolean exists() {
      return this.exists;
   }

   public TableDef setExists(boolean exists) {
      this.exists = exists;
      return this;
   }

   public List getColumns() {
      return this.columns;
   }

   public List getColumnNames() {
      return this.columnNames;
   }

   public TableDef setColumns(List columns) {
      this.columns = columns;
      this.columnNames = (List)columns.stream().map(ColumnDef::getName).collect(Collectors.toList());
      return this;
   }

   public List getPrimaryKeyColumns() {
      return this.primaryKeys;
   }

   public TableDef setPrimaryKeyColumns(List primaryKeys) {
      this.primaryKeys = primaryKeys;
      return this;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         TableDef tableDef = (TableDef)o;
         if (this.exists() != tableDef.exists()) {
            return false;
         } else if (this.isCaseInsensitive() != tableDef.isCaseInsensitive()) {
            return false;
         } else if (!this.getDatabase().equals(tableDef.getDatabase())) {
            return false;
         } else if (!this.getSchema().equals(tableDef.getSchema())) {
            return false;
         } else {
            return !this.getName().equals(tableDef.getName()) ? false : this.getColumnNames().equals(tableDef.getColumnNames());
         }
      } else {
         return false;
      }
   }

   public String getTableName() {
      return this.name;
   }

   public String getFullTableName() {
      return SqlSchemaUtils.getTableReference(this.schema, this.name, this.caseInsensitive);
   }

   public int hashCode() {
      int result = this.getDatabase().hashCode();
      result = 31 * result + this.getSchema().hashCode();
      result = 31 * result + this.getName().hashCode();
      result = 31 * result + this.getColumnNames().hashCode();
      result = 31 * result + (this.isCaseInsensitive() ? 1 : 0);
      result = 31 * result + (this.exists() ? 1 : 0);
      return result;
   }

   public String toString() {
      return "TableDef{database='" + this.database + '\'' + ", schema='" + this.schema + '\'' + ", name='" + this.name + '\'' + '}';
   }
}
