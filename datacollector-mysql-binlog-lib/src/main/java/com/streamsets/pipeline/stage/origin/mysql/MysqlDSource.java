package com.streamsets.pipeline.stage.origin.mysql;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.jdbc.connection.MySQLConnection;

@StageDef(
   version = 3,
   label = "MySQL Binary Log",
   description = "Reads MySQL binary log from MySQL server.",
   icon = "mysql.png",
   execution = {ExecutionMode.STANDALONE},
   resetOffset = true,
   recordsByRef = true,
   upgrader = MySqlSourceUpgrader.class,
   upgraderDef = "upgrader/MysqlDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_qbt_kyh_xx",
   tags = {"SQL", "MySQL", "Aurora", "Amazon", "AWS"}
)
@ConfigGroups(MySQLBinLogConnectionGroups.class)
@GenerateResourceBundle
public class MysqlDSource extends MysqlSource {
   public static final String CONFIG_PREFIX = "config.";
   public static final String CONNECTION_PREFIX = "connection.";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_MYSQL",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public MySQLConnection connection = new MySQLConnection();
   @ConfigDefBean
   public MySQLBinLogConfig config = new MySQLBinLogConfig();

   public MySQLConnection getConnection() {
      return this.connection;
   }

   public MySQLBinLogConfig getConfig() {
      return this.config;
   }
}
