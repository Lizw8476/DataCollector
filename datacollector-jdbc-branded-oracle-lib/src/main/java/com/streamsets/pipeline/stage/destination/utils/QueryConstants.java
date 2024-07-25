package com.streamsets.pipeline.stage.destination.utils;

public class QueryConstants {
   public static final String DESCRIBE_TABLE = "SELECT * FROM ALL_TAB_COLUMNS WHERE TABLE_NAME = '%s' AND OWNER = '%s'";
   public static final String SELECT_PRIMARY_KEY_COLUMNS = "SELECT COLUMN_NAME FROM ALL_CONS_COLUMNS WHERE CONSTRAINT_NAME IN (SELECT CONSTRAINT_NAME FROM ALL_CONSTRAINTS WHERE TABLE_NAME = '%s' AND CONSTRAINT_TYPE = 'P')";
   public static final String CREATE_TABLE = "CREATE TABLE %s.%s (\n  %s\n)";
   public static final String ADD_COLUMN = "ALTER TABLE %s.%s ADD %s %s %s";

   private QueryConstants() {
   }
}
