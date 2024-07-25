package com.streamsets.pipeline.lib.mongodb.atlas.bson;

import com.google.common.base.Joiner;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;

public class BsonConstants {
   public static final String EMPTY = "";
   public static final String SLASH = "/";
   public static final String COMMA = ",";
   public static final String DASH = "-";
   public static final String QUOTE = "\"";
   public static final String EQUALS = "=";
   public static final String DOT = ".";
   public static final String PIPE = "|";
   public static final String ARRAY_FILTER_REFERENCE = "el";
   public static final String PATH_SEPARATOR_BSON = ".";
   public static final String PATH_SEPARATOR_SDC = "/";
   public static final String BSON_ELEMENT_FILTER_SEPARATOR = "|";
   public static final String ARRAY_OPEN = "[";
   public static final String ARRAY_CLOSE = "]";
   public static final String ARRAY_IDENTIFIER_OPEN = "$[";
   public static final String ARRAY_IDENTIFIER_CLOSE = "]";
   public static final String SDC_ATTRIBUTE_SUFFIX_TIMESTAMP = "timestamp";
   public static final String SDC_ATTRIBUTE_SUFFIX_INCREMENT = "increment";
   public static final Joiner JOINER_BSON = Joiner.on(".");
   public static final Joiner JOINER_SDC = Joiner.on("/");
   public static final String TIMESTAMP_STRING_FORMAT = "yyyy-MM-dd HH:mm:ss";
   public static final String OFFSET_CLASS_SEPARATOR = "~!%";
   public static final String OFFSET_FIELD_SEPARATOR = ",";
   public static final DateTimeFormatter DATE_FORMATTER;

   private BsonConstants() {
   }

   static {
      DateTimeFormatterBuilder dateTimeFormatterBuilder = new DateTimeFormatterBuilder();
      dateTimeFormatterBuilder.appendPattern("yyyy-MM-dd HH:mm:ss");
      dateTimeFormatterBuilder.appendFraction(ChronoField.MILLI_OF_SECOND, 0, 6, true);
      DATE_FORMATTER = dateTimeFormatterBuilder.toFormatter();
   }
}
