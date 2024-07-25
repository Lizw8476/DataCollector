package com.streamsets.pipeline.lib.jdbc;

public class SQLStateCodes {
   public static final int SQL_STATE_CODE_STANDARD_LENGTH = 5;
   public static final String NO_DATA_PREFIX = "O2";
   public static final String DYNAMIC_SQL_ERROR_PREFIX = "07";
   public static final String CONNECTION_EXCEPTION_PREFIX = "08";
   public static final String CLIENT_UNABLE_TO_ESTABLISH_THE_CONNECTION = "08001";
   public static final String CONNECTION_NAME_IN_USE = "08002";
   public static final String CONNECTION_DOES_NOT_EXIST = "08003";
   public static final String SERVER_REJECTED_THE_CONNECTION = "08004";
   public static final String CONNECTION_FAILURE = "08006";
   public static final String TRANSACTION_RESOLUTION_UNKNOWN = "08007";
   public static final String COMMUNICATION_LINK_FAILURE = "08S01";
   public static final String INVALID_TOKEN_PREFIX = "0F";
   public static final String SQL_MAPPING_ERROR_PREFIX = "0N";
   public static final String CONSTRAINT_VIOLATION_PREFIX = "23";
   public static final String INVALID_AUTHORIZATION_PREFIX = "28";
   public static final String INVALID_CONNECTION_NAME_PREFIX = "2E";
   public static final String INVALID_SQL_STATEMENT_IDENTIFIER_PREFIX = "30";
   public static final String INVALID_CURSOR_NAME_PREFIX = "34";
   public static final String CURSOR_SENSITIVITY_EXCEPTION_PREFIX = "36";
   public static final String EXTERNAL_FUNCTION_EXCEPTION_PREFIX = "38";
   public static final String EXTERNAL_FUNCTION_CALL_EXCEPTION_PREFIX = "39";
   public static final String INVALID_CATALOG_NAME_PREFIX = "3D";
   public static final String INVALID_SCHEMA_NAME_PREFIX = "3F";
   public static final String SYNTAX_ERROR_OR_ACCESS_RULE_VIOLATION_PREFIX = "42";
   public static final String JAVA_ERRORS_PREFIX = "46";
   public static final String USER_DEFINED_EXCEPTION_PREFIX = "99";
}
