package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ErrorCode;

public enum SQLServerErrors implements ErrorCode {
   SQL_SERVER_INIT_00("Could not connect to the database", "The SSL negotiation has failed and the driver found has not been able to initialize the Connection Pool: {}", "Make sure the connection properties have been properly set to allow SSL connections with the database. Check out Microsoft's documentation on how to [configure the connection](https://learn.microsoft.com/en-us/sql/connect/jdbc/connecting-with-ssl-encryption?view=sql-server-ver15#configuring-the-connection) and how to [set the connection properties](https://learn.microsoft.com/en-us/sql/connect/jdbc/setting-the-connection-properties?view=sql-server-ver15) for more information on how to configure the SQL Server."),
   SQL_SERVER_INIT_01("Use of Multi-Row Operation is not supported for SQL Server", "Use of Multi-Row Operation is not supported for SQL Server", "Please consider disabling the Use Multi-Row Operation as it is not supported for SQL Server databases."),
   SQL_SERVER_INIT_02("Change tracking is not enabled for the table '{}'", "Change tracking is not enabled for the table '{}'. Could not retrieve information for the table from the change tracking system table.", "Please make sure that the tables have change tracking enabled and that this information is correctly reflected in the DB's system tables."),
   SQL_SERVER_INIT_03("Could not retrieve information related to the version of the table '{}' from the database.", "An error has occurred while trying to retrieve the min version of the table '{}' from the change tracking tables' DB information: {}", "Please make sure that the DB has change tracking enabled and that this information is correctly reflected in the DB's system tables. Check the attached exception and previous errors in the log for more information."),
   SQL_SERVER_INIT_04("Could not retrieve information related to the database's change tracking version", "An error has occurred while trying to retrieve the database's current change tracking version: {}", "Please make sure that the tables have change tracking enabled and that this information is correctly reflected in the DB's system tables. Check the attached exception and previous errors in the log for more information."),
   SQL_SERVER_INIT_05("Could not retrieve information related to the database's change tracking version", "An error has occurred while trying to retrieve the database's current change tracking version. The query to check for the current change tracking version has return no information.", "Please make sure that the tables have change tracking enabled and that this information is correctly reflected in the DB's system tables."),
   SQL_SERVER_INIT_06("Could not connect to the database.", "An invalid port number has been indicated in the JDBC Connection String: {}", "Please check the correctness of the JDBC Connection String. Make sure it follows the pattern expected by the database vendor and that the port number indicated is a valid one."),
   SQL_SERVER_00("Error while parsing the value from column \"{}\"."),
   SQL_SERVER_01("Could not recover the data values before the update", "Could not recover the data values before the update, the Before Update record's information has not been stored", "The data values from the Before Update record have not been processed or have been lost. Check the log for previous errors as the Before Update record may have resulted in an error record."),
   SQL_SERVER_02("Could not retrieve information regarding some columns", "Could not get the maximum offset values for some columns: schema={} : table={} : columns={}. Error Code: {} - SQL State: {} - Error Message: {}", "Check the attached exception and previous errors in the log for more information");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private SQLServerErrors(String humanReadableMessage) {
      this(humanReadableMessage, humanReadableMessage, "");
   }

   private SQLServerErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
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
   private static SQLServerErrors[] $values() {
      return new SQLServerErrors[]{SQL_SERVER_INIT_00, SQL_SERVER_INIT_01, SQL_SERVER_INIT_02, SQL_SERVER_INIT_03, SQL_SERVER_INIT_04, SQL_SERVER_INIT_05, SQL_SERVER_INIT_06, SQL_SERVER_00, SQL_SERVER_01, SQL_SERVER_02};
   }
}
