package com.streamsets.stage.config;

public class PrimaryKeyInformation {
   private String tableName;
   private String columnName;
   private String keySequence;

   public PrimaryKeyInformation(String tableName, String columnName, String keySequence) {
      this.tableName = tableName;
      this.columnName = columnName;
      this.keySequence = keySequence;
   }

   public String getTableName() {
      return this.tableName;
   }

   public void setTableName(String tableName) {
      this.tableName = tableName;
   }

   public String getColumnName() {
      return this.columnName;
   }

   public void setColumnName(String columnName) {
      this.columnName = columnName;
   }

   public String getKeySequence() {
      return this.keySequence;
   }

   public void setKeySequence(String keySequence) {
      this.keySequence = keySequence;
   }
}
