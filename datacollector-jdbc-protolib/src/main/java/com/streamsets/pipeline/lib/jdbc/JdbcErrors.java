package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum JdbcErrors implements ErrorCode {
   JDBC_00("Cannot connect to specified database", "Cannot connect to specified database: {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information"),
   JDBC_01("Could not evaluate the SQL Query '{}'", "Failed to evaluate the SQL Query '{}': {}", "Please check the correctness of the SQL Query. You can use the following syntax for it: SELECT <column1 name>, <column2 name> FROM <table name> WHERE <column3 name> = ${record:value(<field path>)}"),
   JDBC_02("Could not execute the query '{}'", "An exception has arisen while executing the query '{}': {}"),
   JDBC_03("Failed to parse column '{}' (of type {}) to field with value '{}'.", "Failed to parse column '{}' (of type {}) to field with value '{}': {}"),
   JDBC_04("No results for query: '{}'"),
   JDBC_05("Failed to retrieve value for column '{}'.", "Failed to retrieve value for column '{}'. The value is only used for logging purposes, this errorcan be safely ignored."),
   JDBC_08("Could not convert the value '{}' in column '{}' of type '{}' into the expected type '{}'", "The query statement could not be constructed because the value '{}' in column '{}' is of type '{}', and it cannot be converted into the expected SQL type '{}': {}"),
   JDBC_09("Could not retrieve information regarding the columns for table '{}'", "Could not retrieve information regarding the columns for table '{}': {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information"),
   JDBC_12("The connection to the database has failed", "The connection to the database has failed: {}", "Please verify that the database is running and that it is still reachable in the direction defined in the JDBC Connection String. Check the attached exception and previous errors in the log for more information."),
   JDBC_13("An error occurred while trying to communicate with the database", "Unknown transaction resolution: {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information"),
   JDBC_14("An error has appeared processing the batch", "Error processing batch: [SQLState:{}][ErrorCode:{}] {} - {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information"),
   JDBC_16("Could not retrieve information regarding the table '{}'", "Could not retrieve information regarding the table '{}': {}", "Please make sure the schema and table names are correct."),
   JDBC_17("Could not retrieve the primary keys' information for table '{}'", "Failed to lookup primary keys for table '{}' : {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information"),
   JDBC_19("The record does not contain the primary key field mapped to the primary key column '{}'"),
   JDBC_22("The record has no fields that match any column in the destination table", "The record has no fields that match any column in the destination table", "Please check if this record is going to the appropriate table"),
   JDBC_23("Can't coerce '{}' of type '{}' to column '{}' of JDBC type '{}'", "Can't coerce '{}' of type '{}' to column '{}' of JDBC type '{}': {}"),
   JDBC_30("This database does not support grouping rows by transactions", "The JDBC driver for this database does not support scrollable cursors, which are required when Transaction ID Column Name is specified.", "Grouping rows by transactions is only available for Microsoft SQL Server. Please check the [Group Rows by Transaction](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/JDBCConsumer.html#concept_e1j_jwv_ht) documentation for more information on this feature."),
   JDBC_35("Parsed record had {} columns but SDC expected {}."),
   JDBC_36("Unsupported type: {}"),
   JDBC_37("Unsupported type '{}' for column '{}'"),
   JDBC_58("An unexpected error has occurred while processing the batch", "An unexpected error has occurred while processing the batch: {}", "Please verify the connectivity to the DB. Check the attached exception and previous errors in the log for more information"),
   JDBC_60("The record does not contain the primary key columns: {}"),
   JDBC_61("Could not deserialize the offsets", "Could not deserialize the offsets: {}"),
   JDBC_66("An unexpected error has occurred", "An unexpected error has occurred: {}", "Please make sure the stage configuration is properly set according to the database vendor. Check the attached exception and previous errors in the log for more information."),
   JDBC_67("An unexpected internal error has occurred", "An unexpected internal error has occurred: {}", "Check the attached exception and previous errors in the log for more information"),
   JDBC_68("Some tables are referring to each other in cyclic fashion.", "Some tables are referring to each other in cyclic fashion.", "You cannot use the referential constraints order when the tables to be read have a cyclic dependency. Please change the Initial Table Order Strategy to None or Alphabetically. Check the documentation on [Initial Table Order Strategy](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/MultiTableJDBCConsumer.html#concept_nff_2hx_4y) for more information."),
   JDBC_69("Unsupported offset column types have been detected.", "The following offset columns have been found using unsupported types: {}"),
   JDBC_70("Unsupported operation in record header: {}", "Unsupported operation in record header: {}", "Please check in the [Processing Changed Data](https://docs.streamsets.com/portal/datacollector/latest/help/datacollector/UserGuide/Pipeline_Design/CDC-Overview.html#concept_np1_wpc_ty) documentation the list of supported operations according to the DB being used."),
   JDBC_77("Could not execute the SQL Query successfully. Giving up after {} errors as per stage configuration.", "Giving up after {} errors as per stage configuration: An error of the type '{}' has occurred attempting to execute the SQL Query '{}'. First error: {}", "Check the attached exception and previous errors in the log for more information"),
   JDBC_78("Retries exhausted, giving up as per stage configuration.", "Retries exhausted, giving up as per stage configuration. First error: {}", "Check the attached exception and previous errors in the log for more information"),
   JDBC_79("Some records in the batch contain invalid data", "Some records in the batch contain invalid data: {}", "Check the attached exception and the following errors in the log for more information"),
   JDBC_85("The following fields have unsupported field types '{}' in the table '{}'"),
   JDBC_89("Error while processing batch of records together", "Error while processing batch of records together: {}", "Check the attached exception and the previous errors in the log for more information"),
   JDBC_90("Record doesn't have any columns for table '{}'"),
   JDBC_91("Unsupported type for column '{}': {} (jdbc type id {})", "Unsupported type for column '{}': {} (jdbc type id {})", "Please take a look at the [PostgreSQL Data Types](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Processors/PostgreSQLMetadata.html#concept_iwv_nz5_mnb) documentation to check the list of data types supported for this stage."),
   JDBC_92("The SQL identifier is null", "The SQL identifier is null", "Please provide non-empty names for the SQL identifiers"),
   JDBC_93("Could not parse the statement '{}': the schema and table should be written as 'schema.table'", "Error parsing {} statement. The table and schema names are not following the pattern 'schema.table' and the table name can't be read.", "Please make sure the schema and table names follow the expected pattern."),
   JDBC_96("Error parsing the records' SQL Field '{}'", "Error parsing the records' SQL Field '{}'. Generic error triggered by '{}'. Additional information: {}", "Please make sure the field follows the SQL syntax. It is recommended to add quotes surrounding the schema and table names, specially when using reserved words. Check the technical details and attached exception for more information on the issue."),
   JDBC_109("A syntax error has been detected while communicating with the database.", "A syntax error has been detected while communicating with the database: {}", "Please check the correctness of the configuration parameter with the error. If this parameter is referring to a field from the database, please make sure it exists and is spelled as specified."),
   JDBC_110("An error has occurred with an access rule or constraint for the database.", "An error has occurred with an access rule or constraint of the database: {}", "Please make sure no access rules or constraints are being broken by connecting of executing queries to the database. Please ensure the user has the required privileges. Check the attached exception for more information on the error."),
   JDBC_111("The query '{}' contains an error.", "The locator token present in the query '{}' does not currently represent any value: {}"),
   JDBC_112("The query '{}' has arisen an error.", "The query '{}' or part of it has been executed on an empty set of data: {}", "Please make sure no parts of the query limit the scope of the execution to an empty set of rows: if the query contains SELECT or SELECT INTO statements make sure they do not return an empty table; if the query contains UPDATE or DELETE statements make sure they identify some rows, and it contains a FETCH statement, make sure the cursor position is not the last row of the table and that the orientation is valid."),
   JDBC_113("The query '{}' contains an SQL error.", "The query '{}' contains a dynamic SQL error: {}", "Please check the correctness of the query: if there are variables or parameters in the query make sure they are correctly used. Check the attached exception for more information on the error."),
   JDBC_114("The query contains some data that cannot be converted to the expected SQL type by the database.", "An SQL mapping error has occurred and some data cannot be converted to the expected SQL type by the database: {}"),
   JDBC_115("An unexpected exception has occurred while querying the database", "An external function exception has occurred while querying the database: {}"),
   JDBC_116("The query '{}' contains an SQL error.", "The query '{}' contains an invalid SQL statement identifier: {}", "Please check the correctness of the query and make sure all the identifiers are correctly spelled. Check the attached exception ofr more information on the error."),
   JDBC_117("The query '{}' contains an SQL error.", "The query '{}' contains an invalid cursor name: {}", "Please check the correctness of the query and make sure all the cursor names are valid. Check the attached exception for more information on the error."),
   JDBC_118("The query '{}' contains an SQL error.", "The query '{}' contains a sensitive cursor, which cannot be defined for the defined statement: {}", "Please remove the sensitive cursor from the query statement."),
   JDBC_119("Could not retrieve information regarding the table '{}'", "The query loading the table context for table '{}' has failed: {}", "Please make sure the table configuration provided is correct, paying special attention to the offsets provided. Check the attached exception for more information on the error."),
   JDBC_120("Invalid Table Name '{}'", "Could not evaluate the expression provided in the Table Name parameter '{}'", "Please verify that the provided expression is correct. If the expression refers to record fields or attributes make sure they are correctly spelled. Take a look at the [Expression Language](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Expression_Language/ExpressionLanguage_overview.html?hl=expression,language) documentation for more information on the supported functions and how to use them."),
   JDBC_203("Could not retrieve information regarding the table '{}'", "An error has occurred while fetching table '{}' from the metadata: {}", "Check the attached exception and the previous errors in the log for more information"),
   JDBC_204("Hex '{}' cannot be converted into a byte array", "Hex '{}' cannot be converted into a byte array: {}"),
   JDBC_205("{} tables have been found but Maximum Number of Tables is set to {}", "{} tables have been found but Maximum Number of Tables is set to {}", "Please consider increasing the Maximum Number of Tables to be read or using -1 depending on the driver being used and how many tables (and with which information) it prefetches by default. Take a look at the [JDBC Mutltitable Consumer](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/MultiTableJDBCConsumer.html#task_kst_m4w_4y) documentation for more information about this parameter."),
   JDBC_206("Invalid column type definition: {}"),
   JDBC_207("The property '{}' is missing from the field '{}'", "The property '{}' is missing from the field '{}'", "Please check how the field is being created. Decimal types of data require SCALE and PRECISION fields, take a look at the [Decimal Precision and Scale Field Attributes](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Processors/PostgreSQLMetadata.html#concept_fyr_gdx_qcb) documentation for more information about these fields."),
   JDBC_208("The field name is empty", "The field name is empty", "The records must have non-empty field names."),
   JDBC_209("Could not retrieve information regarding the database's catalog", "An error has occurred while fetching the database's catalog: {}", "Check the attached exception and the previous errors in the log for more information."),
   JDBC_210("Could not retrieve information regarding the tables matching the table pattern '{}'", "An error has occurred while fetching the tables matching the table pattern '{}' from the metadata: {}", "Check the attached exception and the previous errors in the log for more information."),
   JDBC_300("Record {} has unsupported root type {}", "Record {} has unsupported root type {}", "Check the configuration of the previous stages or consider adding intermediate stages to format correctly the records' data. The record should have a List or Map root format."),
   JDBC_301("Could not write the records to the destination table", "An unexpected execution error has occurred while trying to get the Record Writer: {}", "Check the attached exception and the previous errors in the log for more information"),
   JDBC_302("The field '{}' should be a Map."),
   JDBC_303("A type mismatch has been detected for column '{}': Expected: {}, Actual: {}"),
   JDBC_304("Can't calculate the {} for field '{}' - attribute '{}' is '{}'", "Can't calculate the {} for field '{}' - attribute '{}' is '{}': {}", "Scale and precision fields should be integers. Take a look at the [Decimal Precision and Scale Field Attributes](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Processors/PostgreSQLMetadata.html#concept_fyr_gdx_qcb) documentation for more information about these fields."),
   JDBC_305("Invalid value {} for {} in field '{}', minimum: {}, maximum: {}", "Invalid value {} for {} in field '{}', minimum: {}, maximum: {}", "Take a look at the [Decimal Precision and Scale Field Attributes](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Processors/PostgreSQLMetadata.html#concept_fyr_gdx_qcb) documentation for more information about these fields."),
   JDBC_306("Invalid value {} for scale in field '{}', should be less than or equal to the precision's value: {}", "Invalid value {} for scale in field '{}', should be less than or equal to the precision's value: {}", "Take a look at the [Decimal Precision and Scale Field Attributes](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Processors/PostgreSQLMetadata.html#concept_fyr_gdx_qcb) documentation for more information about these fields."),
   JDBC_307("Invalid decimal value {} in field '{}': a {} of {} is more than expected ({})"),
   JDBC_308("The field '{}' should have subfields 'type' and 'extraInfo', but they are missing or invalid in the metadata record"),
   JDBC_309("Could not connect to the database", "No schema writer has been found for the JDBC Connection String '{}'", "Please use the following format of Connection String to connect to the database: jdbc:postgresql://<host>:<port>/<database>. Take a look at the [Configuring a PostgreSQL Metadata Processor](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Processors/PostgreSQLMetadata.html#task_lpv_zsh_qcb) documentation for more information."),
   JDBC_310("Invalid null value for field '{}'"),
   JDBC_405("An unexpected error has occurred while generating records", "Error while generating records: {}", "Check the attached exception and previous errors in the log for more information"),
   JDBC_500("Could not connect to the database", "The JDBC URL provided is not following the expected pattern (~ 'jdbc:<vendor>://<HOST>[:<PORT>][/<DB>]...')", "Please check how to configure the JDBC URL according to the database being used. You can use the following formats for these database vendors (you can also include other extra information in the URL): MySQL - jdbc:mysql://<host>:<port>/<database_name>; Oracle - jdbc:oracle:<driver_type>:@<host>:<port>:<service_name>; PostgreSQL - jdbc:postgresql://<host>:<port>/<database_name>; SQL Server - jdbc:sqlserver://<host>:<port>;databaseName=<database_name>"),
   JDBC_614("Could not retrieve information related to the user privileges and roles from the database", "Error while querying privileges and roles information: {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information"),
   JDBC_615("Could not select the user '{}'", "An error has occurred while trying to select the user '{}', the query has instead responded with '{}'", "Please verify the connectivity to the DB and the privileges for the user. Check the previous errors in the log for more information"),
   JDBC_619("User does not have the 'alter session' privilege", "User does not have the 'alter session' privilege", "Please provide the user with the 'alter session' privilege for the stage to work properly. Check the documentation on how to [Create a User Account](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleC.html#concept_yj1_qcm_bwb) for more information on which privileges are required and how to grant them to the user."),
   JDBC_621("User does not have the 'logmining' privilege", "User does not have the 'logmining' privilege", "Please provide the user with the 'alter session' privilege for the stage to work properly. Check the documentation on how to [Create a User Account](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleC.html#concept_yj1_qcm_bwb) for more information on which privileges are required and how to grant them to the user."),
   JDBC_622("User does not have the 'set container' privilege", "User does not have the 'set container' privilege", "Please provide the user with the 'alter session' privilege for the stage to work properly. Check the documentation on how to [Create a User Account](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleC.html#concept_yj1_qcm_bwb) for more information on which privileges are required and how to grant them to the user."),
   JDBC_623("User does not have the 'select any transaction' privilege", "User does not have the 'select any transaction' privilege", "Please provide the user with the 'alter session' privilege for the stage to work properly. Check the documentation on how to [Create a User Account](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleC.html#concept_yj1_qcm_bwb) for more information on which privileges are required and how to grant them to the user."),
   JDBC_624("User does not have the 'select any table' privilege", "User does not have the 'select any table' privilege", "Please provide the user with the 'alter session' privilege for the stage to work properly. Check the documentation on how to [Create a User Account](https://docs.streamsets.com/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleC.html#concept_yj1_qcm_bwb) for more information on which privileges are required and how to grant them to the user."),
   JDBC_625("New primary key found not matching the current table information", "The query for the table's metadata has reported a primary key column not found in the columns from the table query: schema - {} / table - {} / column - {}", "This is likely due to a DDL being performed on this table. Please check the state of the table and database and try again."),
   JDBC_641("Could not retrieve the columns for table '{}'", "Unable to obtain columns for table '{}': {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information."),
   JDBC_642("Could not retrieve information regarding the primary keys for table '{}'", "Unable to build primary key description for table '{}': {}", "Please verify the connectivity to the DB and the privileges for the user. Check the attached exception and previous errors in the log for more information."),
   JDBC_700("LogMiner record with operation code UNSUPPORTED(255) for row {} in table {}", "Unexpected Unsupported operation in transaction processing LogMiner record: {}", "Table object definition not supported.");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private JdbcErrors(String message) {
      this(message, message, "");
   }

   private JdbcErrors(String humanReadableMessage, String technicalMessage) {
      this(humanReadableMessage, technicalMessage, "");
   }

   private JdbcErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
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
   private static JdbcErrors[] $values() {
      return new JdbcErrors[]{JDBC_00, JDBC_01, JDBC_02, JDBC_03, JDBC_04, JDBC_05, JDBC_08, JDBC_09, JDBC_12, JDBC_13, JDBC_14, JDBC_16, JDBC_17, JDBC_19, JDBC_22, JDBC_23, JDBC_30, JDBC_35, JDBC_36, JDBC_37, JDBC_58, JDBC_60, JDBC_61, JDBC_66, JDBC_67, JDBC_68, JDBC_69, JDBC_70, JDBC_77, JDBC_78, JDBC_79, JDBC_85, JDBC_89, JDBC_90, JDBC_91, JDBC_92, JDBC_93, JDBC_96, JDBC_109, JDBC_110, JDBC_111, JDBC_112, JDBC_113, JDBC_114, JDBC_115, JDBC_116, JDBC_117, JDBC_118, JDBC_119, JDBC_120, JDBC_203, JDBC_204, JDBC_205, JDBC_206, JDBC_207, JDBC_208, JDBC_209, JDBC_210, JDBC_300, JDBC_301, JDBC_302, JDBC_303, JDBC_304, JDBC_305, JDBC_306, JDBC_307, JDBC_308, JDBC_309, JDBC_310, JDBC_405, JDBC_500, JDBC_614, JDBC_615, JDBC_619, JDBC_621, JDBC_622, JDBC_623, JDBC_624, JDBC_625, JDBC_641, JDBC_642, JDBC_700};
   }
}
