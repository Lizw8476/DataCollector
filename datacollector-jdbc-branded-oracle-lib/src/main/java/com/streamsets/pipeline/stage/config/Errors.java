package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   JDBC_ORACLE_00("Unallowed properties: {}", "The following properties defined in the Additional JDBC Properties section are not valid: {}", "Encryption properties should not be defined in the Additional JDBC Properties section. The SSL/TLS Encryption section should be used instead."),
   JDBC_ORACLE_01("Error processing server PEM certificate", "Error processing server PEM certificate: {}", "The PEM certificate could not be processed. Please make sure that the certificate being used is valid."),
   JDBC_ORACLE_02("Invalid PEM certificate, missing BEGIN/END markers", "Invalid PEM certificate, missing BEGIN/END markers", "The PEM certificate does not have a valid format. Make sure it has the proper format and the BEGIN/END markers."),
   JDBC_ORACLE_03("Field '{}' type '{}' cannot be converted to an Oracle column type", "Error during data drift process. Unable to find a valid Oracle type to create a new column for +field '{}' of type '{}'.", "If the 'Create New Columns as String' option is selected, all new columns generated during the data drift process will be of type VARCHAR2, circumventing this problem. Alternatively you can select the option 'Ignore Fields With Invalid Types' so the pipeline execution does not stop in situations like this (no new columns will be created for types that cannot be converted)."),
   JDBC_ORACLE_04("Table '{}' column '{}' unsupported type '{}'", "Destination table '{}' contains column '{}' of type '{}'. This type is not currently supported by the stage.", "Remove unsupported type from the destination table or create a new table without the unsupported type."),
   JDBC_ORACLE_05("Could not perform SQL operation", "Could not perform SQL operation: {}", "Refer to the error message thrown by the SQL operation to identify the potential cause for the issue."),
   JDBC_ORACLE_06("Table with name '{}' does not exist.", "Table with name '{}' does not exist.", "Make sure that the 'Table Key Columns' section lists one or more valid tables and the list of Key Columns for each table is also valid."),
   JDBC_ORACLE_07("Invalid table name: '{}'", "Invalid table name: '{}'", "Make sure that the 'Table Key Columns' section lists one or more valid tables and the list of Key Columns for each table is also valid.");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private Errors(String message) {
      this(message, message, "");
   }

   private Errors(String humanReadableMessage, String technicalMessage) {
      this(humanReadableMessage, technicalMessage, "");
   }

   private Errors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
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
   private static Errors[] $values() {
      return new Errors[]{JDBC_ORACLE_00, JDBC_ORACLE_01, JDBC_ORACLE_02, JDBC_ORACLE_03, JDBC_ORACLE_04, JDBC_ORACLE_05, JDBC_ORACLE_06, JDBC_ORACLE_07};
   }
}
