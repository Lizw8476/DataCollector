package com.streamsets.pipeline.lib.datawarehouse.sql.table.splitter;

import java.util.regex.Pattern;

public class TableUtils {
   private static final String TABLE_NAME_REGEX = "^(\\[.{1,256}\\])$|^([A-Za-z_]{1}[A-Za-z0-9_#$\\s]{0,255})$";
   public static final Pattern TABLE_NAME_PATTERN = Pattern.compile("^(\\[.{1,256}\\])$|^([A-Za-z_]{1}[A-Za-z0-9_#$\\s]{0,255})$");

   public static boolean isTableNameValid(String tableName) {
      return isTableNameValid(tableName, TABLE_NAME_PATTERN);
   }

   public static boolean isTableNameValid(String tableName, Pattern tableNamePattern) {
      return tableNamePattern.matcher(tableName).matches();
   }

   private TableUtils() {
   }
}
