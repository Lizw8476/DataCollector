package com.streamsets.pipeline.stage.lib.common.snowflake.utils;

public class QueryConstants {
   public static final String CDC_OP = "_CDC_OP_";
   public static final String STAGE_SELECT_TEMPLATE = "\n    SELECT %s\n    FROM @%s/%s\n    (FILE_FORMAT => %s)\n  ";
   public static final String PARQUET_STAGE_SELECT_TEMPLATE = "\n    SELECT %s\n    FROM (%s)\n  ";
   public static final String FQ_ENTITY_TEMPLATE = "%s.%s.%s";
   public static final String STAGE_AND_FILE_SELECT_TEMPLATE = "@%s/%s";
   public static final String COPY_INTO_TABLE_TEMPLATE = "COPY INTO %s\n  FROM %s\n  FILE_FORMAT = ( FORMAT_NAME = '%s' )%s%s\n";
   public static final String COPY_INTO_LOCATION_TEMPLATE = "COPY INTO %s\n  FROM %s\n  FILE_FORMAT = ( FORMAT_NAME = '%s' COMPRESSION = %s FIELD_OPTIONALLY_ENCLOSED_BY='\"' NULL_IF=())%s\n  OVERWRITE = TRUE\n";
   public static final String COPY_INTO_QUERY_TEMPLATE = "(SELECT * FROM %s WHERE %s)";
   public static final String GET_STAGE_TEMPLATE = "GET @%s/%s file://%s PARALLEL=%d\n";
   public static final String CREATE_TABLE = "CREATE TABLE %s.%s.%s (\n  %s\n)";
   public static final String ADD_COLUMN = "ALTER TABLE %s.%s.%s ADD COLUMN %s %s";
   public static final String DESC_TABLE = "DESC TABLE %s.%s.%s";
   public static final String DESC_VIEW = "DESC VIEW %s.%s.%s";
   public static final String ADD_PRIMARY_KEY = "ALTER TABLE %s.%s.%s ADD PRIMARY KEY (%s)";
   public static final String DROP_PRIMARY_KEY = "ALTER TABLE %s.%s.%s DROP PRIMARY KEY";
   public static final String DROP_NOT_NULL = "ALTER TABLE %s.%s.%s ALTER %s DROP NOT NULL";
   public static final String SHOW_TABLES = "SHOW TABLES LIKE %s IN %s.%s";
   public static final String SHOW_VIEWS = "SHOW VIEWS LIKE %s IN %s.%s";
   public static final String CREATE_PIPE_TEMPLATE = "CREATE PIPE IF NOT EXISTS %s AS COPY INTO %s FROM @%s FILE_FORMAT = ( FORMAT_NAME = '%s' ) %s\n";
   public static final String USE_ROLE_TEMPLATE = "USE ROLE %s\n";
   public static final String DESCRIBE_USER_TEMPLATE = "DESCRIBE USER %s\n";
   public static final String SET_GEOGRAPHY_OUTPUT_FORMAT = "ALTER SESSION SET GEOGRAPHY_OUTPUT_FORMAT='%s'";
   public static final String DEFAULT_ROLE_PROPERTY = "DEFAULT_ROLE";
   public static final String PROPERTY_COLUMN_LABEL = "property";
   public static final String PROPERTY_VALUE_COLUMN_LABEL = "property_value";
   public static final String VALUE_COLUMN_LABEL = "value";
   public static final String NULL_PROPERTY_VALUE = "null";
   public static final String JDBC_APPLICATION = "application";
   public static final String JDBC_APPLICATION_NAME = "streamsets";
   public static final String JDBC_WAREHOUSE = "warehouse";
   public static final String JDBC_DATABASE = "db";
   public static final String JDBC_SCHEMA = "schema";
   public static final String JDBC_DRIVER = "driverClassName";
   public static final String JDBC_DRIVER_CLASS_WRAPPER = "com.streamsets.pipeline.stage.lib.common.snowflake.driver.SnowflakeDriverWrapper";
   public static final String JDBC_DRIVER_CLASS = "net.snowflake.client.jdbc.SnowflakeDriver";
   public static final String JDBC_URL = "jdbcUrl";
   public static final String JDBC_IDLE_CONNECTIONS = "minimumIdle";
   public static final String JDBC_IDLE_CONNECTIONS_VALUE = "1";
   public static final String JDBC_POOL_SIZE = "maximumPoolSize";
   public static final String JDBC_AUTHENTICATOR = "authenticator";
   public static final String JDBC_USER = "user";
   public static final String JDBC_PASSWORD = "password";
   public static final String JDBC_PRIVATE_KEY = "privateKey";
   public static final String JDBC_PRIVATE_KEY_FILE = "private_key_file";
   public static final String JDBC_PRIVATE_KEY_PWD = "private_key_file_pwd";
   public static final String JDBC_ROLE = "role";

   private QueryConstants() {
   }
}
