package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ErrorCode;

public enum PostgresqlErrors implements ErrorCode {
   POSTGRES_INIT_00("The following properties cannot be configured via Additional JDBC Configuration Properties: {}", "The following properties cannot be configured via Additional JDBC Configuration Properties: {}", "Please configure these properties via the SSL Mode configuration as defined in the SSL/TLS Encryption documentation for [Aurora PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/AuroraPostgreSQL.html#concept_pgc_n3t_zsb) or [PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/PostgreSQL.html#concept_xvp_4rt_zsb)"),
   POSTGRES_INIT_01("Error while creating the PEM file", "Error while creating the PEM file: {}", "Please make sure the user running the pipelines is able to create files. Check the attached exception for more information."),
   POSTGRES_INIT_02("Invalid PEM certificate, missing BEGIN/END markers", "Invalid PEM certificate, missing BEGIN/END markers", "Please check the PEM certificate is correctly formatted. You must copy and paste the full contents of the PEM encoded certificate into the Server Certificate PEM or Certificate Authority (CA) PEM properties, including the header and footer in the file. Use a text editor to open each PEM encoded certificate, and then copy and paste the full contents of the file into the proper stage property. Take a look at the SSL/TLS Encryption documentation for [Aurora PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/AuroraPostgreSQL.html#concept_pgc_n3t_zsb) or [PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/PostgreSQL.html#concept_xvp_4rt_zsb) for more information on how to properly configure the PEM certificate."),
   POSTGRES_INIT_03("'Transaction' record contents is only supported in Wal2Json format 'Transaction', but '{}' is selected", "'Transaction' record contents is only supported in Wal2Json format 'Transaction', but '{}' is selected", "Please either change the Wal2Json format to 'Transaction' or change the Record Contents value to 'Operation'. Take a look at the [Record Contents and Generated Records](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/PostgreSQL.html#concept_zwv_tw5_n2b) section of the documentation for more information on the format of the records."),
   POSTGRES_INIT_04("No record builder is defined by format '{}' and contents '{}'", "No record builder is defined by format '{}' and contents '{}'", "Transaction record contents can only be used when using the Transaction Wal2Json format. Operation record contents can be generated for all Wal2Json format. Take a look at the [Memory Usage](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/PostgreSQL.html#PostgreSQL-memory) documentation for more information on these options."),
   POSTGRES_INIT_05("Invalid parameter value for Start LSN", "Invalid parameter value for Start LSN", "Please provide a valid value for Start LSN. It cannot be null, empty or 0."),
   POSTGRES_INIT_06("Invalid parameter value for Start Date", "Invalid parameter value for Start Date: {}", "Please provide a valid value for Start Date following the format MM-DD-YYYY HH24:MM:SS"),
   POSTGRES_INIT_07("Invalid parameter value for Initial Change: {}", "Invalid parameter value for Initial Change: {}", "Please select one of the three available options: LATEST, DATE or LSN."),
   POSTGRES_INIT_08("Poll interval (s) '{}' cannot be greater than Batch Time Wait (ms) '{}'"),
   POSTGRES_INIT_09("Could not create the WAL receiver", "Could not create the WAL receiver: {}", "Check the attached exception and previous errors in the log for more information."),
   POSTGRES_INIT_10("The database is not configured to use SSL", "The database is not configured to use SSL: {}", "Please verify that the database is correctly configured to use SSL/TLS or consider changing the SSL/TLS encryption mode to Disabled. For more information on how to configure SSL on the database, please check [PostgreSQL](https://www.postgresql.org/docs/current/libpq-ssl.html)'s documentation."),
   POSTGRES_INIT_13("Could not receive WAL data related to the application {}", "Could not receive data from the WAL Sender related to the application {}. The query validating if the WAL Sender is active has finished before retrieving any data.", "Please check the 'wal_sender_timeout' database configuration value (or 'replication_timeout' in older versions). A value too low could prevent SDC from being able to receive data as the connection is terminated as soon as the timeout is reached. Check PostgreSQL's [Runtime Config Replication](https://www.postgresql.org/docs/current/runtime-config-replication.html#GUC-WAL-SENDER-TIMEOUT) documentation for more information on this parameter and configuration recommendations. Take a look as well at the recommended configurations for the Poll and Status Interval parameters in the [PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/PostgreSQL.html#task_v21_nm4_n2b) or the [Aurora PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/AuroraPostgreSQL.html#task_ilc_x3k_lsb) configuration documentation."),
   POSTGRES_00("The records contain invalid data and cannot be parsed", "The records contain invalid data and cannot be parsed: {}", "Make sure you have installed the wal2json logical decoder and that the user specified in the stage or connection configuration has the replication or superuser role. Take a look at the [PostgreSQL CDC Prerequisites](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/PostgreSQL.html#concept_sv5_44g_45b) documentation for more information on how to install the decoder. Please check the log for any prior errors that could provide further information."),
   POSTGRES_01("Could not find a WAL decoder", "An unexpected internal error occurred: WAL decoder {} not recognized", ""),
   POSTGRES_02("Could not get a WAL decoder", "An unexpected internal error occurred: Missing WAL decoder, the wal2json logical decoder should have been set but no decoder is set.", ""),
   POSTGRES_03("The WAL record is missing some data. Can't configure properly the records.", "WAL (Write Ahead Log) record '{}' does not contain field {}. Can't configure properly the records.", "Please check the log for previous errors or information regarding the replication stream. It should have been configured so that this field is included in the records."),
   POSTGRES_04("When using PostgresSQL wal2json plugin version 2.0 or higher, setting Wal2Json Format to 'Operation' will give better performance."),
   POSTGRES_05("Could not stop the replication slot", "Timeout on stopping replication slot '{}'", "Check the connection to the database and the log for previous errors that may contain more information."),
   POSTGRES_06("Could not query the replication slot", "Error querying replication slot '{}': {}", "Check the attached exception and previous errors in the log for more information."),
   POSTGRES_07("Could not receive the WAL data", "Could not receive data via the WAL Sender. The WAL Sender may no longer be active.", "Check the connection to the database and the log for previous errors that may contain more information. Please make sure the database's configuration parameter 'wal_sender_timeout' (or 'replication_timeout' in older versions) is not too low, as it could prevent SDC from being able to receive data as the connection is terminated as soon as the timeout is reached. Check PostgreSQL's [Runtime Config Replication](https://www.postgresql.org/docs/current/runtime-config-replication.html#GUC-WAL-SENDER-TIMEOUT) documentation for more information on this parameter and configuration recommendations. Take a look as well at the recommended configurations for the Poll and Status Interval parameters in the [PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/PostgreSQL.html#task_v21_nm4_n2b) or the [Aurora PostgreSQL CDC](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Origins/AuroraPostgreSQL.html#task_ilc_x3k_lsb) configuration documentation."),
   POSTGRES_08("Could not generate the records", "CDC Generator is not active. Reason: {}", "Check the connection to the database and the log for previous errors that may contain more information."),
   POSTGRES_14("Could not grant user '{}' the 'rds_replication' role", "Could not grant user '{}' the 'rds_replication' role: {}", "Please make sure the user is properly configured so it can be granted the 'rds_replication' role."),
   POSTGRES_15("CDC is not properly enabled for the database", "CDC is not properly enabled for the database: The WAL level of the database should be 'logical', but it is '{}'.", "Please make sure the WAL level is set to 'logical' and the user has the replication role. Without these conditions CDC is not enabled for the database. Please note that it might be necessary to restart the database after applying these changes for them to be effective."),
   POSTGRES_16("Could not create a replication slot", "An error has occurred while creating the replication slot '{}': {}", "Please make sure that replication slots can be created (max_replications_slots > 0) and that there are no leftover replication slots arising conflicts. Make sure the replication slot name provided only contains lower case letters, numbers and the underscore character. Check the attached exception for more information."),
   POSTGRES_17("There are no available slots to create a new replication slot", "There are no available slots to create a new replication slot: {}", "Please check the replication slots already in use and free some of them or consider increasing the maximum number of replications slots allowed (max_replication_slots). Check PostgreSQL's [Runtime Config Replication](https://www.postgresql.org/docs/current/runtime-config-replication.html#GUC-MAX-REPLICATION-SLOTS) documentation for more information."),
   POSTGRES_18("Could not terminate the replication slot '{}'", "Could not terminate the replication slot '{}': {}", "Check the connection to the database and previous errors in the log for more information. Consider terminating and dropping the replication slot manually to avoid future problems when retrying."),
   POSTGRES_19("Could not drop the replication slot '{}'", "Could not drop the replication slot '{}': {}", "Check the connection to the database and previous errors in the log for more information. The replication slot has previously been terminated but it could not be dropped. Consider dropping the replication slot manually to avoid future problems when retrying.");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private PostgresqlErrors(String message) {
      this(message, message, "");
   }

   private PostgresqlErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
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
   private static PostgresqlErrors[] $values() {
      return new PostgresqlErrors[]{POSTGRES_INIT_00, POSTGRES_INIT_01, POSTGRES_INIT_02, POSTGRES_INIT_03, POSTGRES_INIT_04, POSTGRES_INIT_05, POSTGRES_INIT_06, POSTGRES_INIT_07, POSTGRES_INIT_08, POSTGRES_INIT_09, POSTGRES_INIT_10, POSTGRES_INIT_13, POSTGRES_00, POSTGRES_01, POSTGRES_02, POSTGRES_03, POSTGRES_04, POSTGRES_05, POSTGRES_06, POSTGRES_07, POSTGRES_08, POSTGRES_14, POSTGRES_15, POSTGRES_16, POSTGRES_17, POSTGRES_18, POSTGRES_19};
   }
}
