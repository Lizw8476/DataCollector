package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.ErrorCode;

public enum SQLParserErrors implements ErrorCode {
   SQL_PARSER_00("Record '{}' has null or empty field '{}'"),
   SQL_PARSER_01("Columns '{}' are not present in table '{}'"),
   SQL_PARSER_02("Could not parse the SQL statement '{}'", "Could not parse the SQL statement '{}': {}"),
   SQL_PARSER_03("Unexpected error creating a parser job", "Unexpected error preparing the parser tasks and adding the record to the parser thread: {}", "Check the attached exception and previous errors in the log for more information"),
   SQL_PARSER_04("Could not retrieve information regarding table '{}' from the database", "Unexpected error gathering metadata for table '{}': {}", "Check the attached exception and previous errors in the log for more information"),
   SQL_PARSER_05("Record to parse does not contain primary key specification: {}"),
   SQL_PARSER_06("Could not obtain the information related to the primary keys from the record's header", "Unable to deserialize primary key specification '{}': {}"),
   SQL_PARSER_07("The Target Field needs to start with '[' or '/'"),
   SQL_PARSER_08("Could not parse the SQL statement '{}'", "Could not parse the SQL statement '{}': the SQL statement does not follow the expected SQL syntax", "Please make sure the statement follows the expected format defined for SQL statements"),
   SQL_PARSER_09("Invalid Date format '{}'", "Could not parse the Date format '{}': {}", "Please provide a valid Date format according to the [accepted date patterns](https://docs.oracle.com/javase/8/docs/api/java/time/format/DateTimeFormatterBuilder.html#appendPattern-java.lang.String-) by Java"),
   SQL_PARSER_10("Invalid Timestamp with local timezone format '{}'", "Could not parse the Timestamp with local timezone format '{}': {}", "Please provide a valid Timestamp with local timezone format according to the [accepted date patterns](https://docs.oracle.com/javase/8/docs/api/java/time/format/DateTimeFormatterBuilder.html#appendPattern-java.lang.String-) by Java"),
   SQL_PARSER_11("Invalid Zoned DateTime format '{}'", "Could not parse the Zoned DateTime format '{}': {}", "Please provide a valid Zoned DateTime format according to the [accepted date patterns](https://docs.oracle.com/javase/8/docs/api/java/time/format/DateTimeFormatterBuilder.html#appendPattern-java.lang.String-) by Java");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private SQLParserErrors(String message) {
      this(message, message, "");
   }

   private SQLParserErrors(String humanReadableMessage, String technicalMessage) {
      this(humanReadableMessage, technicalMessage, "");
   }

   private SQLParserErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
      this.humanReadableMessage = humanReadableMessage;
      this.technicalMessage = technicalMessage;
      this.remediationSteps = remediationSteps;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.humanReadableMessage;
   }

   public String getTechnicalMessage() {
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static SQLParserErrors[] $values() {
      return new SQLParserErrors[]{SQL_PARSER_00, SQL_PARSER_01, SQL_PARSER_02, SQL_PARSER_03, SQL_PARSER_04, SQL_PARSER_05, SQL_PARSER_06, SQL_PARSER_07, SQL_PARSER_08, SQL_PARSER_09, SQL_PARSER_10, SQL_PARSER_11};
   }
}
