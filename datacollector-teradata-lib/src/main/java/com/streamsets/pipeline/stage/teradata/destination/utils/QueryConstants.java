package com.streamsets.pipeline.stage.teradata.destination.utils;

public class QueryConstants {
   public static final String CDC_OPERATION = "_CDC_OP_";
   public static final String HELP_TABLE = "HELP TABLE %s.%s";
   public static final String SELECT_PRIMARY_KEY_COLUMNS = "SELECT ColumnName FROM DBC.IndicesV WHERE IndexType='K' AND DatabaseName='%s' AND TableName='%s'";
   public static final String TABLE_PREFIX = "sdc_tmp_%s_%s";
   public static final String CREATE_TABLE = "CREATE MULTISET TABLE %s.%s (\n  %s\n)";
   public static final String TABLE_VALUE = "?";
   public static final String ADD_COLUMN = "ALTER TABLE %s.%s ADD %s %s";
   public static final String CREATE_FOREIGN_TABLE = "CREATE MULTISET FOREIGN TABLE %s.%s, EXTERNAL SECURITY %s.%s, MAP = TD_MAP1 (\n  %s\n) USING ( LOCATION ('%s') %s )";
   public static final String FOREIGN_TABLE_CSV_OPTIONS = "HEADER ('FALSE') ROWFORMAT ('{\"field_delimiter\":\"%s\",\"record_delimiter\":\"\\n\"}')\n";
   public static final String FOREIGN_TABLE_PARQUET_OPTIONS = "STOREDAS ('PARQUET')";
   public static final String DROP_TABLE = "DROP TABLE %s.%s";
   public static final String INSERT_INTO_FASTLOAD = "INSERT INTO %s.%s VALUES (%s)";
   public static final int MAX_FASTLOAD_EXCEPTION_DEPTH = 5;
   public static final int FASTLOAD_PARAMETER_INDEX = 1;
   public static final int FASTLOAD_STREAM_LENGTH = -1;
   public static final String INSERT_INTO_TABLE = "INSERT INTO %s.%s (\n  %s\n) SELECT \n  %s\n FROM %s.%s";
   public static final String INSERT_MERGE_TEMPLATE = "MERGE INTO %s.%s AS TARGET\n  USING %s.%s AS STAGE\n  ON %s\n  %s\n  WHEN NOT MATCHED THEN INSERT \n    %s\n    VALUES %s\n";
   public static final String DELETE_MERGE_TEMPLATE = "MERGE INTO %s.%s AS TARGET\n  USING %s.%s AS STAGE\n  ON %s AND %s\n  WHEN MATCHED THEN DELETE\n";
   public static final String TERADATA_DRIVER_NAME = "com.streamsets.pipeline.stage.teradata.lib.TeraDriverWrapper";
   public static final String TERADATA_JDBC_PREFIX = "jdbc:teradata:";
   public static final String URL_FASTLOADCSV = "TYPE=FASTLOADCSV";
   public static final String URL_FASTLOAD_SESSIONS = "SESSIONS=%s";
   public static final String JDBC_DRIVER = "driverClassName";
   public static final String JDBC_URL = "jdbcUrl";
   public static final String JDBC_USER = "user";
   public static final String JDBC_PASSWORD = "password";
   public static final String JDBC_IDLE_CONNECTIONS = "minimumIdle";
   public static final String JDBC_IDLE_CONNECTIONS_VALUE = "1";
   public static final String JDBC_POOL_SIZE = "maximumPoolSize";

   private QueryConstants() {
   }
}
