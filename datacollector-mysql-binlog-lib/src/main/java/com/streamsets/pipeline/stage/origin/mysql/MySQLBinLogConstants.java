package com.streamsets.pipeline.stage.origin.mysql;

import java.util.regex.Pattern;

public final class MySQLBinLogConstants {
   public static final int MODERN_MYSQL_MAJOR_VERSION = 8;
   public static final String BINLOG_ROW_METADATA_FULL = "FULL";
   public static final String SHOW_BINLOG_ROW_METADATA = "show variables where variable_name = 'binlog_row_metadata'";
   public static final String CURRENT_COLUMNS_SQL = "select column_name, column_type from information_schema.columns where table_schema = ? and table_name = ? order by ordinal_position";
   public static final String COMMENT_REGULAR_EXPRESSION_IN = "\\/\\*.*?\\*\\/";
   public static final String COMMENT_REGULAR_EXPRESSION_OUT = "";
   public static final Pattern COMMENT_REGULAR_PATTERN = Pattern.compile("\\/\\*.*?\\*\\/", 2);
   public static final String SPACES_REGULAR_EXPRESSION_IN = " {2,}";
   public static final String SPACES_REGULAR_EXPRESSION_OUT = " ";
   public static final String ALTER_TABLE = "alter table";
   public static final String ALTER_IGNORE_TABLE = "alter ignore table";
   public static final String DROP_TABLE = "drop table";
}
