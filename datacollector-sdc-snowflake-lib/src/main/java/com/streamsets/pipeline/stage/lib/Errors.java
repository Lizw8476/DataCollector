package com.streamsets.pipeline.stage.lib;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SNOWFLAKE_03("Field '{}' with type '{}' cannot be converted to a Snowflake column type", "Field '{}' with type '{}' cannot be converted to a Snowflake column type", "Please select a valid data type for the Field. Alternatively to avoid error records, set the configuration to ignore Fields with invalid data types. The list of valid data types is specified in the [Generated Data Types](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#concept_n31_3s4_ggb) section of the Snowflake documentation."),
   SNOWFLAKE_10("Could not add the staged file '{}' to the Snowpipe", "Could not add the staged file '{}' to pipe: {}", "Please make sure the following [Snowpipe Prerequisites](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#concept_nzd_mgj_2gb) are complete."),
   SNOWFLAKE_11("Could not initialize Snowflake configuration: {}", "Could not initialize Snowflake configuration due to failure in SQL DataSource creation: {}", "Please verify that the stage configuration is correct and check the attached exception and previous errors in the log for more information. Take a look at the [Configuring a Snowflake Destination](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#task_nfs_c2k_mfb) section of the Snowflake documentation."),
   SNOWFLAKE_12("Could not connect to Snowflake for ingesting stage file", "Could not create Snowflake IngestManager: {}", "Check the attached exception and previous errors in the log for more information. This could be caused by incorrect configuration. Take a look at the [Configuring a Snowflake Destination](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#task_nfs_c2k_mfb) section of the Snowflake documentation."),
   SNOWFLAKE_14("Column '{}' from table '{}' has unsupported type '{}'", "Column '{}' from table '{}' has unsupported type '{}'", "The data type is unsupported. Please check the [Generated Data Types](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#concept_n31_3s4_ggb) section of the Snowflake documentation for the list supported data types."),
   SNOWFLAKE_15("The Stage Location '{}' provided in the configuration is invalid", "Invalid Stage Location '{}'", "The Stage Location provided is invalid. Please check the list of supported stage locations in the [Create a Snowflake Stage](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#concept_uyn_dqj_2gb) section of the Snowflake documentation."),
   SNOWFLAKE_16("The query '{}' failed to execute", "The query '{}' failed to execute with error: {}", "Please make sure the entity name is correct and the user has appropriate permissions to run the query, also check the attached exception and logs for more information. Take a look at the [Define a Role](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#concept_w3y_d14_5jb) section for more information."),
   SNOWFLAKE_17("Could not open JDBC connection to Snowflake", "Failed to open JDBC connection to Snowflake: {}", "Please verify the connectivity to the DB and the privileges for the user, also check the attached exception and logs for more information."),
   SNOWFLAKE_18("Could not connect to Snowpipe endpoint '{}'", "Could not connect to Snowpipe endpoint '{}': {}", "Please make sure the host and port info is correct."),
   SNOWFLAKE_22("Stage File Name Prefix cannot start with '/'"),
   SNOWFLAKE_23("Could not Merge staged file '{}'", "Failure in running the MERGE command for staged file '{}': {}", "Please check the configuration and error handling guidelines for MERGE command in the [MERGE Prerequisites](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Snowflake.html#concept_b3x_zt4_5jb) section of the Snowflake documentation."),
   SNOWFLAKE_25("CDC data is only supported for Standalone pipeline execution mode"),
   SNOWFLAKE_26("CDC data is only supported for single-threaded pipelines"),
   SNOWFLAKE_29("The Snowflake load request has failed", "Snowflake load request failed: {}", "Check the attached exception and previous errors in the log for more information"),
   SNOWFLAKE_38("Failed to remove the temporary staged file {} during clean up", "Could not cleanup the staged file {}: {}", "Please verify that the stage name is correct."),
   SNOWFLAKE_43("Snowpipe Data Collector stage does not support file purging", "Snowpipe Data Collector stage does not support file purging", "Please set the Purge Stage File After Ingesting configuration to false while using Snowpipe"),
   SNOWFLAKE_44("The Private Key Path provided in the configuration is invalid", "Private Key Path provided is invalid", "Please provide the correct path to the private key file"),
   SNOWFLAKE_45("Could not retrieve the Private Key with given password", "Could not retrieve Private Key with given password: {}", "Please make sure the Private Key Password is valid"),
   SNOWFLAKE_46("Could not obtain stage URL", "Could not obtain stage URL", "Please make sure the stage information provided is valid"),
   SNOWFLAKE_47("Could not create a temporary file format", "Could not create a temporary file format: {}", "Please make sure the database, schema and file format are valid"),
   SNOWFLAKE_48("Could not obtain the region for the specified stage", "Could not obtain the region for the specified stage", "Please make sure the Stage Database, Stage Schema and the Snowflake Stage Name are valid"),
   SNOWFLAKE_50("Could not initialize the stage due to missing/incorrect configuration", "Could not obtain any valid '{}'"),
   SNOWFLAKE_51("The table name '{}' is invalid", "The table name '{}' is not valid", "Please check [Snowflake identifier requirements](https://docs.snowflake.com/en/sql-reference/identifiers-syntax) and fix the table name."),
   SNOWFLAKE_52("Table Auto Create is not set and table '{}' does not exist", "Table Auto Create is not set and table '{}' does not exist", "Please turn on Table Auto Create or make sure the table '{}' exists"),
   SNOWFLAKE_53("Snowpipe does not support processing CDC data", "CDC data cannot be ingested using Snowpipe", "Snowpipe does not support processing CDC data. Please change the configuration"),
   SNOWFLAKE_57("All of the key columns must be associated with a table", "All of the key columns must be associated with a table", "Please verify that all the key columns are present in the table"),
   SNOWFLAKE_58("The table name '{}' is invalid. It must follow Snowflake naming conventions for a table", "Invalid table name: '{}'. It must follow Snowflake naming conventions for a table", "Please change the table name to follow Snowflake naming conventions"),
   SNOWFLAKE_59("Failed to write the records due to an internal error", "Could not get a Stage File Accessor instance to write the records: '{}'", "Please check the underlying error log for more information"),
   SNOWFLAKE_60("Error trying to evaluate table name '{}' using expression language", "Error trying to evaluate table name '{}' using expression language: {}", "Check if the table name expression is valid."),
   SNOWFLAKE_63("Could not create temporary directory", "Could not create temporary directory: {}", "Please make sure SDC has valid permissions for creating temporary directory {}"),
   SNOWFLAKE_64("Failed to create a file '{}' in the temporary directory", "Failed to create a file '{}' in the temporary directory: {}", "Please make sure SDC has valid permissions for creating file {} in temporary directory"),
   SNOWFLAKE_65("File upload to Snowflake failed"),
   SNOWFLAKE_66("Stage name cannot contain '%'. Table stages are not supported.", "Stage name cannot contain '%'. Table stages are not supported.", "Please make sure the table name doesn't contain '%'"),
   SNOWFLAKE_67("Could not clean up the local file", "Could not cleanup the local file: {}", "Please make sure SDC has valid permissions for cleaning up file {}"),
   SNOWFLAKE_68("There are conflicting role configurations. The Snowflake Role Name property and the additional Connection Properties specify different roles.", "The Snowflake Role Name does not match the role provided in Connection Properties ", "As a best practice, configure only the role in the Snowflake Role Name property."),
   SNOWFLAKE_69("An error has occurred while writing to the pipe '{}' to process file '{}'", "An error has occurred while writing to the pipe '{}' to process file '{}': {}", "Please check the underlying error log for more information"),
   SNOWFLAKE_70("Snowpipe Auto Create must be enabled when using Snowpipe with Table Auto Create", "Snowpipe Auto Create must be enabled when using Snowpipe with Table Auto Create", "Please enable the Snowpipe Auto Create from the stage configuration"),
   SNOWFLAKE_71("Could not create file format '{}'", "Error occurred while creating file format '{}': {}", "Please verify that the user meets [Access Control Requirements](https://docs.snowflake.com/en/sql-reference/sql/create-file-format#access-control-requirements) for creating file format."),
   SNOWFLAKE_72("Could not create stage '{}'", "Error occurred while creating stage '{}': {},Please verify that the user meets [Access Control Requirements](https://docs.snowflake.com/en/sql-reference/sql/create-stage#access-control-requirements) for creating a stage"),
   SNOWFLAKE_73("Failed to write record while copying file", "Error while copying file from remote: {}"),
   SNOWFLAKE_74("Using expression language requires auto-creation of stages on Snowflake", "Using expression language requires auto-creation of stages on Snowflake", "Please set the Auto-Create Stage configuration to true to use expression language."),
   SNOWFLAKE_75("Error while parsing specified File Format results", "Error while parsing specified File Format results: {}"),
   SNOWFLAKE_76("Snowpipe does not support loading from user stages (~)"),
   SNOWFLAKE_77("Could not get staged file '{}'", "The query to get staged file '{}' failed with error: {}"),
   SNOWFLAKE_78("Could not parse records from file '{}'", "Could not parse records from file '{}': {}"),
   SNOWFLAKE_80("Unsupported authentication method: {}", "Unsupported authentication method: {}", "Please select the authentication method form OAuth, User Credentials and Key Pair. Select None if authentication is not required."),
   SNOWFLAKE_82("Could not return the Stage File Accessor instance: {}"),
   SNOWFLAKE_83("Unsupported data format: '{}'", "Unsupported data format: '{}'", "Please use a supported file format"),
   SNOWFLAKE_84("Cannot compress file with PARQUET Data Format", "Cannot compress file with PARQUET Data Format", "Please select Use Compression Codec on the Data tab"),
   SNOWFLAKE_85("Table Configuration pattern list was resolved in no tables to read data from", "Table Configuration pattern list was resolved in no tables to read data from", "Please verify that the table name and the where clause are accurately configured."),
   SNOWFLAKE_86("Warehouse does not exists, or operation cannot be performed.", "Error occurred while executing query '{}' : {}", "Please verify the warehouse configured in the connection exists."),
   SNOWFLAKE_87("Database does not exists, or operation cannot be performed.", "Error occurred while executing query '{}' : {}", "Please verify the database configured in the connection exists."),
   SNOWFLAKE_88("Schema does not exists, or operation cannot be performed.", "Error occurred while executing query '{}' : {}", "Please verify the schema configured in the connection exists and belongs to the configured database."),
   SNOWFLAKE_90("Could not get the schema for the table {}", "Failed to perform SQL operation to get table definition for table {}: {}"),
   SNOWFLAKE_91("Unable to create table {}", "Failed to perform SQL operation to create table {}: {}"),
   SNOWFLAKE_92("Unable to add columns to table {}", "Failed to perform SQL operation to add columns to table {}: {}"),
   SNOWFLAKE_93("Unable to set primary keys to table {}", "Failed to perform SQL operation to set primary keys to table {}: {}"),
   SNOWFLAKE_94("Could not set geography output format", "Failed to perform SQL operation to set geography output format: {}"),
   SNOWFLAKE_95("Could not perform SHOW table/view operation", "Failed to perform SQL SHOW table/view query: {}"),
   SNOWFLAKE_101("Could not add the staged file '{}' to pipe {} due to incorrect URI", "Failed to add the staged file '{}' to pipe {} due to URISyntaxException: {}", "Please verify that the staged file name '{}' and pipe name '{} 'are valid. For more information check the underlying error log"),
   SNOWFLAKE_102("Could not add the staged file '{}' to pipe", "Failed to add the staged file '{}' to pipe due to IOException {}", "Please check the underlying error log for more information"),
   SNOWFLAKE_110("Could not connect to Snowflake while uploading staged file", "Connection error occurred while attempting to upload staged file: {}"),
   SNOWFLAKE_111("Could not connect to Snowflake while querying for staged file", "Connection error occurred while attempting to get staged file: {}"),
   SNOWFLAKE_112("Could not connect to Snowflake while cleaning up staged files", "Connection error occurred while attempting to clean up staged files: {}"),
   SNOWFLAKE_113("Could not connect to Snowflake while merging staged files", "Connection error occurred while attempting to merge staged files: {}"),
   SNOWFLAKE_114("Warehouse is required", "Warehouse is required", "Update the connection with a default warehouse or override the parameter in the stage configuration"),
   SNOWFLAKE_115("Database is required", "Database is required", "Update the connection with a default database or override the parameter in the stage configuration"),
   SNOWFLAKE_116("Schema is required", "Schema is required", "Update the connection with a default schema or override the parameter in the stage configuration"),
   SNOWFLAKE_117("Warehouse is required", "Warehouse is required", "Please, specify a value to be used as the default warehouse in the connection"),
   SNOWFLAKE_118("Database is required", "Database is required", "Please, specify a value to be used as the default database in the connection"),
   SNOWFLAKE_119("Schema is required", "Schema is required", "Please, specify a value to be used as the default schema in the connection");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private Errors(String humanReadableMessage) {
      this(humanReadableMessage, humanReadableMessage, "");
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
      return new Errors[]{SNOWFLAKE_03, SNOWFLAKE_10, SNOWFLAKE_11, SNOWFLAKE_12, SNOWFLAKE_14, SNOWFLAKE_15, SNOWFLAKE_16, SNOWFLAKE_17, SNOWFLAKE_18, SNOWFLAKE_22, SNOWFLAKE_23, SNOWFLAKE_25, SNOWFLAKE_26, SNOWFLAKE_29, SNOWFLAKE_38, SNOWFLAKE_43, SNOWFLAKE_44, SNOWFLAKE_45, SNOWFLAKE_46, SNOWFLAKE_47, SNOWFLAKE_48, SNOWFLAKE_50, SNOWFLAKE_51, SNOWFLAKE_52, SNOWFLAKE_53, SNOWFLAKE_57, SNOWFLAKE_58, SNOWFLAKE_59, SNOWFLAKE_60, SNOWFLAKE_63, SNOWFLAKE_64, SNOWFLAKE_65, SNOWFLAKE_66, SNOWFLAKE_67, SNOWFLAKE_68, SNOWFLAKE_69, SNOWFLAKE_70, SNOWFLAKE_71, SNOWFLAKE_72, SNOWFLAKE_73, SNOWFLAKE_74, SNOWFLAKE_75, SNOWFLAKE_76, SNOWFLAKE_77, SNOWFLAKE_78, SNOWFLAKE_80, SNOWFLAKE_82, SNOWFLAKE_83, SNOWFLAKE_84, SNOWFLAKE_85, SNOWFLAKE_86, SNOWFLAKE_87, SNOWFLAKE_88, SNOWFLAKE_90, SNOWFLAKE_91, SNOWFLAKE_92, SNOWFLAKE_93, SNOWFLAKE_94, SNOWFLAKE_95, SNOWFLAKE_101, SNOWFLAKE_102, SNOWFLAKE_110, SNOWFLAKE_111, SNOWFLAKE_112, SNOWFLAKE_113, SNOWFLAKE_114, SNOWFLAKE_115, SNOWFLAKE_116, SNOWFLAKE_117, SNOWFLAKE_118, SNOWFLAKE_119};
   }
}
