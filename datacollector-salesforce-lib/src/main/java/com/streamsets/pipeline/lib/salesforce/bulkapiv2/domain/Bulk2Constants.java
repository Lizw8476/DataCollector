package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import java.util.concurrent.TimeUnit;

public class Bulk2Constants {
   public static final int THREADS_DISPERSION_FACTOR = 1;
   public static final String EMPTY_STRING = "";
   public static final String SPACE = " ";
   public static final String CONTROL_CHARACTERS = "[\n\r\t]";
   public static final String NEW_LINE = "\n";
   public static final String CARRIAGE_RETURN = "\r";
   public static final String TAB = "\t";
   public static final String OFFSET_PLACEHOLDER = "(?i)\\$\\{offset\\}";
   public static final String CONF_PREFIX = "conf";
   public static final int MAXIMUM_CHARACTERS_PER_COLUMN = 1048576;
   public static final String OAUTH_SPACE = "OAuth ";
   public static final String REQUEST_PARAMETER_MAX_RECORDS = "maxRecords";
   public static final String REQUEST_PARAMETER_LOCATOR = "locator";
   public static final String SOAP_ENDPOINT_PREFIX = "/services/Soap/";
   public static final String API_VERSION_FIELD = "apiVersion";
   public static final String API_VERSION = "forceConfig.apiVersion";
   public static final String AUTH_ENDPOINT_FIELD = "authEndpoint";
   public static final String AUTH_ENDPOINT = "forceConfig.authEndpoint";
   public static final String INITIAL_OFFSET_FIELD = "initialOffset";
   public static final String INITIAL_OFFSET = "forceConfig.initialOffset";
   public static final String QUERY_EXISTING_DATA_FIELD = "queryExistingData";
   public static final String QUERY_EXISTING_DATA = "forceConfig.queryExistingData";
   public static final String SOQL_QUERY_FIELD = "soqlQuery";
   public static final String SOQL_QUERY = "forceConfig.queryExistingData";
   public static final String FIELD_MAPPINGS_FIELD = "fieldMappings";
   public static final String FIELD_MAPPINGS = "forceConfig.fieldMappings";
   public static final String API_VERSION_PATTERN = "\\d*.0";
   public static final String COLUMN_ACCESS_PROVIDER = ".";
   public static final int FIRST_COLUMN_INDEX = 0;
   public static final long MINIMUM_QUERIES_MILLISECONDS_DELAY = 1000L;
   public static final String DATE_OFFSET_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSSZ";
   public static final String SOQLOperatorAnd = "and";
   public static final String SOQLOperatorGreater = ">";
   public static final String SOQLOperatorGreaterOrEqual = ">=";
   public static final String SOQLOperatorLesser = "<";
   public static final String SOQLOperatorLesserOrEqual = "<=";
   public static final String SOQLStringDelimiter = "'";
   public static final String SOQLIdentifierDelimiter = "\"";
   public static final String SOQLNoDelimiter = "";
   public static final String EXCEPTION_INFO_DELIMITER = " - ";
   public static final long HTTP_CONNECTION_IDLE_TIMEOUT = 7200000L;
   public static final long REQUEST_RETRIES_WAIT;
   public static final long REQUEST_RETRIES_COUNT = 10L;
   public static final long REQUEST_RETRIES_TIME;
   public static final long FUTURE_GET_WAIT = 60L;
   public static final long FUTURE_GET_SLEEP;
   public static final int METADATA_CACHE_LOAD_SLEEP = 1000;
   public static final int METADATA_CACHE_LOAD_RETIRES = 60;
   public static final int METADATA_CACHE_SLEEP = 100;
   public static final int METADATA_CACHE_RETIRES = 600;
   public static final RequestRetryPolicy RETRY_POLICY;
   public static final int MINIMUM_RECORDS_PER_QUERY = 10000;
   public static final int MAXIMUM_RECORDS_PER_THREAD_UNLIMITED = -1;
   public static final int MAXIMUM_RECORDS_PER_THREAD = -1;
   public static final String THREAD_NAME_PATTERN = "Salesforce Bulk API 2 slice from %s to %s";
   public static final String RECORD_SOURCE_ID_PATTERN = "o: %s - pk: %s - ts: %d";
   public static final String CACHE_NAME = "Bulk2LookupProcessor";
   public static final long CACHE_TIMEOUT = 600000L;
   public static final int LOOKUP_PROCESSOR_THREAD_POOL_SIZE = 5;
   public static final int LOOKUP_PROCESSOR_SET_SIZE = 20000;
   public static final String NULL_LOCATOR = "null";
   public static final String DUMMY_OFFSET = "*";
   public static final String SINGLE_QUERY_LOOKUP_FINISHED_OK = "ok";
   public static final String SINGLE_QUERY_LOOKUP_FINISHED_KO = "ko";
   public static final long WRITER_TIMEOUT_SECONDS = 600L;

   static {
      REQUEST_RETRIES_WAIT = TimeUnit.SECONDS.toMillis(45L);
      REQUEST_RETRIES_TIME = TimeUnit.MINUTES.toMillis(25L);
      FUTURE_GET_SLEEP = TimeUnit.SECONDS.toMillis(30L);
      RETRY_POLICY = RequestRetryPolicy.TIME;
   }
}
