package com.streamsets.pipeline.lib.datawarehouse.utils;

public class QueryConstants {
   public static final String CREATE_TABLE = "CREATE TABLE %s.%s.%s ( %s )";
   public static final String WITH_CLAUSE = "WITH ( %s )";
   public static final String PARTITION_CLAUSE = "PARTITION (%s %s FOR VALUES ( %s ))";
   public static final String RANGE_LEFT = "RANGE LEFT";
   public static final String RANGE_RIGHT = "RANGE RIGHT";
   public static final String DISTRIBUTION_CLAUSE = "DISTRIBUTION = HASH ( %s )";
   public static final String CREATE_SCHEMA = "CREATE SCHEMA %s";
   public static final String SQL_ADD_COLUMN_TEMPLATE = "ALTER TABLE %s ADD %s";
   public static final String COPY_INTO_TEMPLATE = "COPY INTO %s FROM '%s' WITH ( FILE_TYPE = 'CSV', FIELDQUOTE = '''', FIELDTERMINATOR = ',', ROWTERMINATOR='0X0A'%s)";
   public static final String CREDENTIAL_TEMPLATE = ", CREDENTIAL=(IDENTITY='%s'%s)";
   public static final String SECRET_TEMPLATE = ", SECRET='%s'";
   public static final String AUTH_ENDPOINT_TEMPLATE = "https://login.microsoftonline.com/%s/oauth2/token";
   public static final String CDC_OPERATION = "_CDC_OP_";
   public static final String TABLE_PREFIX = "sdc_tmp_%s";
   public static final String MERGE_TEMPLATE = "MERGE INTO %s.%s AS TARGET\n  USING %s AS STAGE\n  ON %s\n  WHEN MATCHED AND (%s) THEN UPDATE \n    %s\n  WHEN MATCHED AND (%s) THEN DELETE\n  WHEN NOT MATCHED AND (%s) THEN INSERT \n    %s\n    VALUES %s;\n";
   public static final String DROP_TABLE = "DROP TABLE %s.%s";
   public static final int PRECISION_DEFAULT_VALUE = 38;
   public static final int PRECISION_MAX_VALUE = 38;
   public static final int SCALE_DEFAULT_VALUE = 0;
   public static final int SCALE_MAX_VALUE = 37;

   private QueryConstants() {
   }
}
