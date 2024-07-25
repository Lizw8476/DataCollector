package com.streamsets.pipeline.stage.origin.jdbc.cdc.constants;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class OracleConstants {
   public static final String ROOT_CONTAINER = "cdb$root";
   public static final String SEED_CONTAINER = "pdb$seed";
   public static final String TIME_FORMAT = "'HH24:MI:SS.FF'";
   public static final String TIME_ZONED_FORMAT = "'HH24:MI:SS.FF TZH:TZM'";
   public static final String DATE_FORMAT = "'DD-MM-YYYY HH24:MI:SS'";
   public static final String TIMESTAMP_FORMAT = "'YYYY-MM-DD HH24:MI:SS.FF'";
   public static final String ZONED_TIMESTAMP_FORMAT = "'YYYY-MM-DD HH24:MI:SS.FF TZH:TZM'";
   public static String GMT = "GMT";
   public static String UTC = "UTC";
   public static String PLUS = "+";
   public static String MINUS = "-";
   public static final String NUMERIC_CHARACTERS = "'.,'";
   public static final String REGEXP_ANCHOR_START = "^";
   public static final String REGEXP_ANCHOR_END = "$";
   public static final String REGEXP_CONTENT_ANYTHING = ".*";
   public static final String REGEXP_ALL = "^.*$";
   public static final String REGEXP_NONE = "^$";
   public static final String REGEXP_CASE_INSENSITIVE = "i";
   public static final String REGEXP_CASE_SENSITIVE = "c";
   public static final String STATEMENT_COMMENT_START = "/* ";
   public static final String STATEMENT_COMMENT_END = " */";
   public static final LocalDateTime EMPTY_LOGMINER_DATETIME = LocalDateTime.of(LocalDate.of(2111, 1, 1), LocalTime.of(0, 59, 59, 0));
   public static final BigDecimal EMPTY_LOGMINER_CHANGE;
   public static final String RAW_COLUMN = "\"COL %d\"";
   public static final String NAMED_COLUMN = "\"%s\"";
   public static final int MAX_ITEMS_IN_SIMPLE_IN_CLAUSE = 1000;
   public static final BigDecimal MAX_CHANGE_VALUE;
   public static final BigDecimal SUP_CHANGE_VALUE;
   public static final BigDecimal MAGIC_XIDSQN_NUMBER;
   public static final String MAGIC_XIDSQN_HEXADECIMAL = "FFFFFFFF";
   public static final String NO_ROWID = "AAAAAAAAAAAAAAAAAA";
   public static final BigDecimal FIRST_SEQUENCE;
   public static final BigDecimal SECOND_SEQUENCE;
   public static final String UNKNOWN_SCHEMA = "UNKNOWN";
   public static final String UNKNOWN_TABLE = "UNKNOWN";
   public static final String RENAME_PREDICATE = "rename";
   public static final String LONG_TRANSACTION_IDENTIFIER_TEMPLATE = "%s.%s.%s";
   public static final String EDGE_TRANSACTION_IDENTIFIER_TEMPLATE = "%s.%s.4294967295";
   public static final String SHORT_TRANSACTION_IDENTIFIER_TEMPLATE = "%s.%s";
   public static final String STRING_FOR_NULL_FIELD = "";
   public static final BigDecimal NO_CHANGE;
   public static final BigDecimal NO_DATA_OBJECT;
   public static final String CASE_SENSITIVE_NAME_ENCLOSING_CHARACTER = "\"";

   static {
      EMPTY_LOGMINER_CHANGE = BigDecimal.ZERO;
      MAX_CHANGE_VALUE = new BigDecimal("9295429630892703743");
      SUP_CHANGE_VALUE = new BigDecimal("18446744073709551615");
      MAGIC_XIDSQN_NUMBER = BigDecimal.valueOf(4294967295L);
      FIRST_SEQUENCE = BigDecimal.ONE;
      SECOND_SEQUENCE = new BigDecimal(2);
      NO_CHANGE = BigDecimal.ZERO;
      NO_DATA_OBJECT = BigDecimal.ZERO;
   }
}
