package com.streamsets.pipeline.stage.common.hive;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.List;

@ConnectionDef(
   label = "Hive",
   type = "STREAMSETS_HIVE",
   description = "Connects to Hive",
   version = 1,
   upgraderDef = "upgrader/HiveConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(HiveConnectionGroups.class)
public class HiveConnection {
   public static final String TYPE = "STREAMSETS_HIVE";
   @ConfigDef(
      required = true,
      label = "JDBC URL",
      type = Type.CREDENTIAL,
      description = "JDBC URL used to connect to Hive.Use a valid JDBC URL format, such as: jdbc:hive2://<host>:<port>/<dbname>.",
      defaultValue = "jdbc:hive2://<host>:<port>/default",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public CredentialValue hiveJDBCUrl;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "org.apache.hive.jdbc.HiveDriver",
      label = "JDBC Driver Name",
      description = "The fully-qualified JDBC driver class name",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public String hiveJDBCDriver;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Credentials",
      displayPosition = 21,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public boolean useCredentials;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Username",
      displayPosition = 22,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Password",
      displayPosition = 23,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public CredentialValue password;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "/etc/hive/conf",
      label = "Hadoop Configuration Directory",
      description = "An absolute path or a directory under SDC resources directory to load core-site.xml, hdfs-site.xml and hive-site.xml files.",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public String confDir;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Additional Hadoop Configuration",
      description = "Additional configuration properties. Values here override values loaded from config files.",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   @ListBeanModel
   public List additionalConfigProperties;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Additional JDBC Configuration Properties",
      description = "Additional properties to pass to the underlying JDBC driver.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "HIVE"
   )
   @ListBeanModel
   public List driverProperties;
   private String evaluatedHiveJDBCUrl = null;

   public String getHiveJDBCUrl() {
      if (this.evaluatedHiveJDBCUrl == null) {
         this.evaluatedHiveJDBCUrl = this.hiveJDBCUrl.get();
      }

      return this.evaluatedHiveJDBCUrl;
   }

   public void setHiveJDBCUrl(String hiveJDBCUrl) {
      this.evaluatedHiveJDBCUrl = hiveJDBCUrl;
   }
}
