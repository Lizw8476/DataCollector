package com.streamsets.pipeline.stage.lib.common.snowflake.fileformat;

import com.google.common.base.Preconditions;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.JsonFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.QuotingMode;
import com.streamsets.stage.config.data.fileformat.XmlFileFormatConfig;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;

public final class FileFormatGenerator {
   public static final String CREATE_CSV_FILE_FORMAT_TEMPLATE = "create file format %s type = CSV FIELD_DELIMITER='%s' TRIM_SPACE = %b FIELD_OPTIONALLY_ENCLOSED_BY = '%s' ESCAPE = '%s' ESCAPE_UNENCLOSED_FIELD = '%s'";
   public static final String NONE = "NONE";
   public static final String CREATE_JSON_FILE_FORMAT_TEMPLATE = "create file format %s type = JSON TRIM_SPACE = %b STRIP_OUTER_ARRAY = %b STRIP_NULL_VALUES = %b";
   public static final String CREATE_AVRO_ORC_PARQUET_FILE_FORMAT_TEMPLATE = "create file format %s type = %s TRIM_SPACE = %b";
   public static final String CREATE_XML_FILE_FORMAT_TEMPLATE = "create file format %s type = XML PRESERVE_SPACE = %b STRIP_OUTER_ELEMENT = %b;";
   public static final String NULL_IF = " NULL_IF = (%s);";
   public static final String AVRO = "AVRO";
   public static final String ORC = "ORC";
   public static final String PARQUET = "PARQUET";
   private static final String COMMA = ",";

   private FileFormatGenerator() {
   }

   public static String getStringOf(Character unescapedChar) {
      String escapedChar;
      switch (unescapedChar) {
         case '\b':
            escapedChar = "\\b";
            break;
         case '\t':
            escapedChar = "\\t";
            break;
         case '\n':
            escapedChar = "\\n";
            break;
         case '\f':
            escapedChar = "\\f";
            break;
         case '\r':
            escapedChar = "\\r";
            break;
         case '"':
            escapedChar = "\"";
            break;
         case '\'':
            escapedChar = "\\'";
            break;
         case '\\':
            escapedChar = "\\\\";
            break;
         default:
            escapedChar = String.valueOf(unescapedChar);
      }

      return escapedChar;
   }

   public static String generateCsvFileFormat(String fileFormatName, CsvFileFormatConfig config, SnowflakeFileFormatConfig snowflakeFileFormatConfig) {
      return generateCSVFileFormatCreateSQL(fileFormatName, config.getQuotingMode(), config.getColumnSeparator(), snowflakeFileFormatConfig.isTrimSpaces(), Optional.ofNullable(config.getQuoteChar()), Optional.ofNullable(config.getEscapeChar()), snowflakeFileFormatConfig.getNullIf());
   }

   public static String generateJsonFileFormat(String fileFormatName, JsonFileFormatConfig config, SnowflakeFileFormatConfig snowflakeFileFormatConfig) {
      return generateJSONFileFormatSQL(fileFormatName, snowflakeFileFormatConfig.isTrimSpaces(), config.isStripOuterArray(), config.isStripNulls(), snowflakeFileFormatConfig.getNullIf());
   }

   public static String generateAvroFileFormat(String fileFormatName, SnowflakeFileFormatConfig snowflakeFileFormatConfig) {
      return generateAvroFileFormatSQL(fileFormatName, snowflakeFileFormatConfig.isTrimSpaces(), snowflakeFileFormatConfig.getNullIf());
   }

   public static String generateOrcFileFormat(String fileFormatName, SnowflakeFileFormatConfig snowflakeFileFormatConfig) {
      return generateORCFileFormatSQL(fileFormatName, snowflakeFileFormatConfig.isTrimSpaces(), snowflakeFileFormatConfig.getNullIf());
   }

   public static String generateParquetFileFormat(String fileFormatName, SnowflakeFileFormatConfig snowflakeFileFormatConfig) {
      return generateParquetFileFormatSQL(fileFormatName, snowflakeFileFormatConfig.isTrimSpaces(), snowflakeFileFormatConfig.getNullIf());
   }

   public static String generateXmlFileFormat(String fileFormatName, XmlFileFormatConfig config) {
      return generateXMLFileFormatSQL(fileFormatName, config.isPreserveSpaces(), config.isStripOuterElement());
   }

   public static String generateCSVFileFormatCreateSQL(String entityName, QuotingMode mode, Character columnSeparator, boolean trimSpaces, Optional quoteCharacter, Optional escapeCharacter, List nullStrings) {
      String fileFormatQuery = "";
      switch (mode) {
         case QUOTED:
            Preconditions.checkArgument(quoteCharacter.isPresent(), "Quote char is required");
            fileFormatQuery = String.format("create file format %s type = CSV FIELD_DELIMITER='%s' TRIM_SPACE = %b FIELD_OPTIONALLY_ENCLOSED_BY = '%s' ESCAPE = '%s' ESCAPE_UNENCLOSED_FIELD = '%s'", entityName, getStringOf(columnSeparator), trimSpaces, getStringOf((Character)quoteCharacter.get()), "NONE", "NONE");
            break;
         case ESCAPED:
            Preconditions.checkArgument(escapeCharacter.isPresent(), "Escape char is required");
            fileFormatQuery = String.format("create file format %s type = CSV FIELD_DELIMITER='%s' TRIM_SPACE = %b FIELD_OPTIONALLY_ENCLOSED_BY = '%s' ESCAPE = '%s' ESCAPE_UNENCLOSED_FIELD = '%s'", entityName, getStringOf(columnSeparator), trimSpaces, "NONE", getStringOf((Character)escapeCharacter.get()), getStringOf((Character)escapeCharacter.get()));
      }

      if (nullStrings != null && !nullStrings.isEmpty()) {
         fileFormatQuery = fileFormatQuery.concat(" EMPTY_FIELD_AS_NULL = false");
      }

      return addNullIf(nullStrings, fileFormatQuery);
   }

   public static String generateJSONFileFormatSQL(String entity, boolean trimSpaces, boolean stripOuterArray, boolean stripNulls, List nullStrings) {
      String fileFormatQuery = String.format("create file format %s type = JSON TRIM_SPACE = %b STRIP_OUTER_ARRAY = %b STRIP_NULL_VALUES = %b", entity, trimSpaces, stripOuterArray, stripNulls);
      return addNullIf(nullStrings, fileFormatQuery);
   }

   public static String generateXMLFileFormatSQL(String entity, boolean preserveSpace, boolean stripOuterElement) {
      return String.format("create file format %s type = XML PRESERVE_SPACE = %b STRIP_OUTER_ELEMENT = %b;", entity, preserveSpace, stripOuterElement);
   }

   public static String generateAvroFileFormatSQL(String entity, boolean trimSpaces, List nullStrings) {
      return generateAvroOrcParquet("AVRO", entity, trimSpaces, nullStrings);
   }

   public static String generateORCFileFormatSQL(String entity, boolean trimSpaces, List nullStrings) {
      return generateAvroOrcParquet("ORC", entity, trimSpaces, nullStrings);
   }

   public static String generateParquetFileFormatSQL(String entity, boolean trimSpaces, List nullStrings) {
      return generateAvroOrcParquet("PARQUET", entity, trimSpaces, nullStrings);
   }

   private static String generateAvroOrcParquet(String type, String entity, boolean trimSpaces, List nullStrings) {
      String fileFormatQuery = String.format("create file format %s type = %s TRIM_SPACE = %b", entity, type, trimSpaces);
      return addNullIf(nullStrings, fileFormatQuery);
   }

   private static @NotNull String addNullIf(List nullStrings, String fileFormatQuery) {
      if (nullStrings != null && !nullStrings.isEmpty()) {
         String nullIfString = nullStrings.stream().map((s) -> {
            return "'" + s + "'";
         }).collect(Collectors.joining(","));
         fileFormatQuery = fileFormatQuery.concat(String.format(" NULL_IF = (%s);", nullIfString));
      } else {
         fileFormatQuery = fileFormatQuery + ";";
      }

      return fileFormatQuery;
   }
}
