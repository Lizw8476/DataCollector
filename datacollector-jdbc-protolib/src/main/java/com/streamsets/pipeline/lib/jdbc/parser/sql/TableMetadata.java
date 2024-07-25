package com.streamsets.pipeline.lib.jdbc.parser.sql;

import java.util.HashMap;
import java.util.Map;

public class TableMetadata {
   private String schema;
   private String table;
   private Map columns;
   private Map whereValues = new HashMap();

   public String getSchema() {
      return this.schema;
   }

   public void setSchema(String schema) {
      this.schema = schema;
   }

   public String getTable() {
      return this.table;
   }

   public void setTable(String table) {
      this.table = table;
   }

   public Map<String, String> getColumns() {
      return this.columns;
   }

   public void setColumns(Map columns) {
      this.columns = columns;
   }

   public Map getWhereValues() {
      return this.whereValues;
   }

   public void setWhereValues(Map whereValues) {
      this.whereValues = whereValues;
   }
}
