package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryTablePartition;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class TableDefImpl implements TableDef {
   private String database;
   private String schema;
   private String name;
   private List<ColumnDef> columns;
   private List columnNames;
   private boolean caseSensitive;
   private boolean exists;
   private BigQueryTablePartition partition;
   private static final int HASH_CONSTANT = 31;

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

   public TableDef setUpperCaseSchema(boolean caseSensitive) {
      this.caseSensitive = caseSensitive;
      return this;
   }

   public boolean isCaseSensitive() {
      return this.caseSensitive;
   }

   public boolean exists() {
      return this.exists;
   }

   public TableDef setExists(boolean exists) {
      this.exists = exists;
      return this;
   }

   public List<ColumnDef> getColumns() {
      return this.columns;
   }

   public List getColumnNames() {
      return this.columnNames;
   }

   public TableDef setColumns(List columns) {
      this.columns = columns;
      this.columnNames = ((List<ColumnDef>)columns).stream().map(ColumnDef::getName).collect(Collectors.toList());
      return this;
   }

   public List getPrimaryKeyColumns() {
      return Collections.emptyList();
   }

   public TableDef setPrimaryKeyColumns(List primaryKeys) {
      return this;
   }

   public TableDef setPartition(BigQueryTablePartition partition) {
      this.partition = partition;
      return this;
   }

   public BigQueryTablePartition getPartition() {
      return this.partition;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         TableDef tableDef = (TableDef)o;
         if (this.exists() != tableDef.exists()) {
            return false;
         } else if (this.isCaseSensitive() != tableDef.isCaseSensitive()) {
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

   public int hashCode() {
      int result = this.getDatabase().hashCode();
      result = 31 * result + this.getSchema().hashCode();
      result = 31 * result + this.getName().hashCode();
      result = 31 * result + this.getColumnNames().hashCode();
      result = 31 * result + (this.isCaseSensitive() ? 1 : 0);
      result = 31 * result + (this.exists() ? 1 : 0);
      return result;
   }

   public String toString() {
      return String.format("TableDef{database='%s', dataset='%s', name='%s'}", this.database, this.schema, this.name);
   }
}
