package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   ORACLE_02("Failed to read the data from table '{}.{}'", "Something went wrong while creating the tasks to read the data from table '{}.{}' from the database", "This issue can happen if the table that you want to read from is empty. Please make sure the table is not empty. Check previous errors in the log for more information."),
   ORACLE_03("An error occurred while trying to retrieve information about the tables matching the pattern '{}.{}'", "An error occurred while trying to retrieve information about the tables matching the pattern '{}.{}': {}", "Make sure the defined table and schema names match the ones in the database. If the table or schema names contain lower-case letters, make sure to enable the Case Sensitive option. Note that the table and schema names can be expressed in SQL-like syntax. For more information on this, check the [Schema and Table Names](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleBulk.html#concept_wvc_rt3_lhb) section of the Oracle Bulkload documentation, and [Oracle's guide on Pattern-matching Conditions for SQL Language](https://docs.oracle.com/en/database/oracle/oracle-database/19/sqlrf/Pattern-matching-Conditions.html#GUID-3FA7F5AB-AC64-4200-8F90-294101428C26). Check the attached exception and previous errors in the log for more information."),
   ORACLE_06("An execution error occurred while waiting for the stage to complete all the processes after the pipeline was stopped", "An execution error occurred while waiting for the stage to complete all the processes after the pipeline was stopped: {}", "Check the attached exception and previous errors in the log for more information"),
   ORACLE_08("Oracle driver not found", "Oracle driver not found", "Due to licensing constraints, StreamSets is not permitted to ship some JDBC drivers, such as the ones for MySQL and Oracle. Please verify that the driver jar file is correctly installed in the expected directory and the sdc-security.policy has been updated. Take a look at the [Prerequisites](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleBulk.html#concept_qz3_4yk_1hb) section of our documentation for more information on how to install the Oracle JDBC driver. Additionally, you can also check the [Install External Libraries](https://docs.streamsets.com/portal/datacollector/latest/help/datacollector/UserGuide/Configuration/ExternalLibs.html#concept_pdv_qlw_ft) guide for further information."),
   ORACLE_10("Could not retrieve information regarding table '{}.{}' from the database", "Could not retrieve information regarding table '{}.{}' from the database: {}", "Please verify the connectivity to the database and the privileges for the user. Check the attached exception and previous errors in the log for more information."),
   ORACLE_11("Could not parse the column '{}' of type '{}' with value '{}'", "Could not parse the column '{}' of type '{}' with value '{}': {}"),
   ORACLE_12("No table name patterns have been configured to be read for schema '{}'", "No table name patterns have been configured to be read for schema '{}'", "Please specify a pattern of table names that you want to read from for each schema defined in the Tables configuration. You can use SQL wildcards to define a set of tables within a schema or across multiple schemas. Take a look at the [Schema and Table Names](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleBulk.html#concept_wvc_rt3_lhb) section of the Oracle Bulkload documentation for additional information."),
   ORACLE_13("No table name patterns have been configured to be read for one row of table configurations", "No table name patterns have been configured to be read for one row of table configurations", "Please specify a pattern of table names that you want to read from for each schema defined in the Tables configuration. You can use SQL wildcards to define a set of tables within a schema or across multiple schemas. Take a look at the [Schema and Table Names](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleBulk.html#concept_wvc_rt3_lhb) section of the Oracle Bulkload documentation for additional information."),
   ORACLE_14("Failed to parse the information retrieved from the database", "Failed to parse the metadata retrieved from the database regarding the tables matching the configuration: {}", "Please verify the connectivity to the database and the privileges for the user. Check the attached exception and previous errors in the log for more information."),
   ORACLE_15("No data has been found in any table matching the configuration provided", "No data has been found in any table matching the configuration provided", "Make sure the Table configurations provided match the names of the tables in the database, and that there is some data in these tables. Take a look at the [Schema and Table Names](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleBulk.html#concept_wvc_rt3_lhb) section of the Oracle Bulkload documentation for information on how to configure these parameters. Additionally, you can take a look at [Oracle's guide on Pattern-matching Conditions for SQL Language](https://docs.oracle.com/en/database/oracle/oracle-database/19/sqlrf/Pattern-matching-Conditions.html#GUID-3FA7F5AB-AC64-4200-8F90-294101428C26) for more information on how to use this syntax and its wildcards."),
   ORACLE_16("Failed to read the data from table '{}.{}'", "Failed to read the data from table '{}.{}', could not create the block and task partitions to read data from the table: {}", "Please verify the connectivity to the database and the privileges for the user. Check the attached exception and previous errors in the log for more information."),
   ORACLE_17("Failed to read the data from table '{}.{}'", "An error occurred while trying to read the data from table '{}.{}' from the database: {}", "Please make sure the table is not empty or has been altered since the pipeline was started. If that's the case, please consider resetting the origin and restarting the pipeline. Check previous errors in the log for more information."),
   ORACLE_18("Could not retrieve information regarding this record", "Could not retrieve the metadata and fields information for this record: {}"),
   ORACLE_19("Could not process the record", "Could not process the record: {}"),
   ORACLE_20("No tables have been configured to be read", "No tables have been configured to be read", "Please specify the tables that you want to read. You can use SQL wildcards to define a set of tables within a schema or across multiple schemas. Take a look at the [Schema and Table Names](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/OracleBulk.html#concept_wvc_rt3_lhb) section of the Oracle Bulkload documentation for additional information.");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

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
      return new Errors[]{ORACLE_02, ORACLE_03, ORACLE_06, ORACLE_08, ORACLE_10, ORACLE_11, ORACLE_12, ORACLE_13, ORACLE_14, ORACLE_15, ORACLE_16, ORACLE_17, ORACLE_18, ORACLE_19, ORACLE_20};
   }
}
