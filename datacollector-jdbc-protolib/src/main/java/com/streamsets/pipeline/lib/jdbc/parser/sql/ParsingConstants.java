package com.streamsets.pipeline.lib.jdbc.parser.sql;

import java.util.regex.Pattern;

public class ParsingConstants {
   public static final Pattern WRITE_FUNCTION_NAME_PATTERN = Pattern.compile("dbms_lob\\.write", 2);
   public static final Pattern TRIM_FUNCTION_NAME_PATTERN = Pattern.compile("dbms_lob\\.trim", 2);
   public static final Pattern ERASE_FUNCTION_NAME_PATTERN = Pattern.compile("dbms_lob\\.erase", 2);
   public static final Pattern HEX_TO_RAW_PATTERN = Pattern.compile("\"HEXTORAW\\('([0-9A-Fa-f])'\\)\"", 2);
   public static final Pattern STRING_PATTERN = Pattern.compile("'[^']+'", 2);
   public static final Pattern INTEGER_PATTERN = Pattern.compile("[\\d]+");
}
