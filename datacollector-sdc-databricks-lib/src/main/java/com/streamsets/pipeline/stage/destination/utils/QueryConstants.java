package com.streamsets.pipeline.stage.destination.utils;

public class QueryConstants {
   public static final String PLACEHOLDER_FOR_DEFAULT_FIELD_PARTITION = "streamsets_default_partition_column_for_EL_tables";
   public static final String FIELD_PARTITION_DEFAULT_TOKEN = "*";
   public static final String CDC_OPERATION = "_CDC_OP_";
   public static final String DEFAULT_NULL_VALUE = "\\N";
   public static final String COPY_INTO_TEMPLATE = "COPY INTO %s FROM (%s) FILEFORMAT = %s %s COPY_OPTIONS ('force' = 'true')";
   public static final String CSV_FORMAT_OPTIONS = "FORMAT_OPTIONS ('header' = 'false','quote' = '\\%s','delimiter' = '\\%s','escape' = '\\%s','nullValue' = '%s' )";
   public static final String STRING_VALUE_ESCAPED = "\\%s";
   public static final String STRING_VALUE_NO_ESCAPED = "%s";
   public static final String SELECT_FROM_STAGE = "SELECT %s FROM \"%s/%s\"";
   public static final String DESCRIBE_TABLE = "DESCRIBE TABLE %s";
   public static final String DELTA_CHECK = "SELECT * FROM %s VERSION AS OF 0";
   public static final String CREATE_TABLE = "CREATE TABLE %s (%s) USING DELTA";
   public static final String TABLE_LOCATION = " LOCATION '%s%s'";
   public static final String PARTITIONED_BY = " PARTITIONED BY (%s)";
   public static final String TABLE_PREFIX = "sdc_tmp_%s";
   public static final String TABLE_UNITY_CATALOG_FORMAT = "%s.%s";
   public static final String DROP_TABLE = "DROP TABLE %s";
   public static final String ADD_COLUMN = "ALTER TABLE %s ADD COLUMNS (%s %s)";
   public static final String ENTITY_ALREADY_EXISTS_DATABRICKS_RESPONSE = "already exists";
   public static final String JDBC_APPLICATION = "application";
   public static final String JDBC_APPLICATION_NAME = "streamsets";
   public static final String JDBC_DRIVER = "driverClassName";
   public static final String JDBC_URL = "jdbcUrl";
   public static final String JDBC_IDLE_CONNECTIONS = "minimumIdle";
   public static final String JDBC_IDLE_CONNECTIONS_VALUE = "1";
   public static final String JDBC_POOL_SIZE = "maximumPoolSize";
   public static final String ENABLE_ARROW = "EnableArrow";

   private QueryConstants() {
   }
}
