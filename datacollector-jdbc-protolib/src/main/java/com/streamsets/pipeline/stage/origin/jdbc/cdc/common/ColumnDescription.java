package com.streamsets.pipeline.stage.origin.jdbc.cdc.common;

public class ColumnDescription {
   private final Integer type;
   private boolean primaryKey;
   private boolean nullable;

   public ColumnDescription(Integer type) {
      this(type, false);
   }

   public ColumnDescription(Integer type, boolean primaryKey) {
      this(type, primaryKey, true);
   }

   public ColumnDescription(boolean nullable) {
      this(null, false, nullable);
   }

   public ColumnDescription(Integer type, boolean primaryKey, boolean nullable) {
      this.primaryKey = false;
      this.nullable = true;
      this.type = type;
      this.setPrimaryKey(primaryKey);
      this.setNullable(nullable);
   }

   public Integer getType() {
      return this.type;
   }

   public boolean isPrimaryKey() {
      return this.primaryKey;
   }

   public void setPrimaryKey(boolean primaryKey) {
      this.primaryKey = primaryKey;
   }

   public boolean isNullable() {
      return this.nullable;
   }

   public void setNullable(boolean nullable) {
      this.nullable = nullable;
   }

   public String toString() {
      return "type" + '=' + '\'' + this.getType() + '\'' + ',' + "primaryKey" + '=' + '\'' + this.isPrimaryKey() + '\'' + ',' + "isNullable" + '=' + '\'' + this.isNullable() + '\'';
   }
}
