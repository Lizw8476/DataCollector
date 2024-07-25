package com.streamsets.pipeline.stage.webclient.common.constant;

import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public abstract class RuntimeConstants {
   public static final int MIN = Integer.MIN_VALUE;
   public static final int MAX = Integer.MAX_VALUE;
   public static final String LOCAL_DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss.SSS";
   public static final String ZONED_DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss.SSS VV";
   public static final DateTimeFormatter LOCAL_DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
   public static final DateTimeFormatter ZONED_DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS VV");
   public static final String SERIALIZATION_ENTRY_DELIMITER = " & ";
   public static final String SERIALIZATION_KEY_BEAN_DELIMITER = ": ";
   public static final String SERIALIZATION_KEY_VALUE_DELIMITER = "= ";
   public static final String SERIALIZATION_FIELD_DELIMITER = " - ";
   public static final String LIST_TO_STRING_FOR_MESSAGE_DELIMITER = " - ";
   public static final int MAX_BATCH_SIZE_NONE = Integer.MIN_VALUE;
   public static final int MAX_BATCH_WAIT_TIME_NONE = Integer.MIN_VALUE;
   public static final int MAX_BATCH_SIZE_NO_RECORD = 0;
   public static final int MAX_BATCH_WAIT_TIME_FOREVER = -1;
   public static final int MAX_BATCH_WAIT_TIME_NOWAIT = 0;
   public static final long MAX_BATCH_WAIT_TIME_PROBE;
   public static final long MAX_BATCH_WAIT_TIME_CHECK;
   public static final long MAX_BATCH_WAIT_TIME_EXTRA;
   public static final int MAX_BATCH_SIZE_PREVIEW = 10;
   public static final int MAX_BATCH_WAIT_TIME_PREVIEW = 5000;
   public static final String NO_ID_PARSER = "";
   public static final String NO_OFFSET_FOR_PARSER = "0";
   public static final String NO_HTTP_MESSAGE = "<none>";
   public static final String NO_SOURCE = "";
   public static final String SLASH = "/";
   public static final String ROOT = "/";
   public static final TimeUnit PAGINATION_INTERVAL_UNIT;
   public static final int PAGINATION_INTERVAL_AMOUNT = 300;
   public static final TimeUnit PAGINATION_POLL_UNIT;
   public static final int PAGINATION_POLL_AMOUNT = 3000;
   public static final String PLAN_ENDPOINT = "Plan Endpoint";
   public static final String ENDPOINT_EVALUATOR = "Endpoint Evaluator";
   public static final String STOP_EVALUATOR = "Stop Evaluator";
   public static final String BODY_EVALUATOR = "Body Evaluator";
   public static final String CONTENT_TYPE = "Content-Type";
   public static final String EMPTY_KEYSTORE_PASSWORD_STRING = "";
   public static final char[] EMPTY_KEYSTORE_PASSWORD_BYTES;
   public static final String EXPRESSION_EVALUATOR = "Expression Evaluator";
   public static final Optional BASE_RECORD;

   static {
      MAX_BATCH_WAIT_TIME_PROBE = TimeUnit.SECONDS.toMillis(1L);
      MAX_BATCH_WAIT_TIME_CHECK = TimeUnit.SECONDS.toMillis(30L);
      MAX_BATCH_WAIT_TIME_EXTRA = TimeUnit.SECONDS.toMillis(5L);
      PAGINATION_INTERVAL_UNIT = TimeUnit.MILLISECONDS;
      PAGINATION_POLL_UNIT = TimeUnit.MILLISECONDS;
      EMPTY_KEYSTORE_PASSWORD_BYTES = new char[0];
      BASE_RECORD = Optional.empty();
   }
}
