package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.jdbc.BrandedHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import java.util.Properties;

public class SapHanaHikariPoolConfigBean extends BrandedHikariPoolConfigBean {
   private static final String JDBC_SAP_CONNECTION_WITH_PORT_STRING_TEMPLATE = "jdbc:sap://%s:%d/?databaseName=%s";
   public static final String SPLIT_BATCH_COMMANDS = "splitBatchCommands";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Host",
      description = "IP address or host name where to access the database",
      displayPosition = 7,
      group = "JDBC"
   )
   public String hostSAP = "";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Port",
      description = "Port to access the database",
      displayPosition = 8,
      group = "JDBC"
   )
   public int portSAP = -1;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Database",
      description = "Database name",
      displayPosition = 9,
      group = "JDBC"
   )
   public String databaseNameSAP = "";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Split Batch Commands",
      description = "Allows split and parallel execution of batch commands on partitioned tables",
      displayPosition = 1,
      group = "SAP_HANA"
   )
   public boolean splitBatchCommandsSAP = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Include SAP HANA Connection Details",
      description = "Includes SAP HANA connection details in a SapHANA record header",
      displayPosition = 2,
      group = "SAP_HANA"
   )
   public boolean pullClientInfoSAP = false;

   public String getConnectionString() {
      return String.format("jdbc:sap://%s:%d/?databaseName=%s", this.hostSAP, this.portSAP, this.databaseNameSAP);
   }

   public boolean isSplitBatchCommandsSAP() {
      return this.splitBatchCommandsSAP;
   }

   public Properties getDriverProperties() throws StageException {
      Properties driverProperties = super.getDriverProperties();
      if (this.isSplitBatchCommandsSAP()) {
         driverProperties.setProperty("splitBatchCommands", "TRUE");
      } else {
         driverProperties.remove("splitBatchCommands");
      }

      return driverProperties;
   }

   public DatabaseVendor getVendor() {
      return DatabaseVendor.UNKNOWN;
   }
}
