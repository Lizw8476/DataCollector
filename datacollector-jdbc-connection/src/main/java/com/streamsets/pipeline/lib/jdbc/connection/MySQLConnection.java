package com.streamsets.pipeline.lib.jdbc.connection;

import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.lib.jdbc.connection.common.AbstractJdbcConnection;
import com.streamsets.pipeline.lib.jdbc.connection.common.JdbcConnectionGroups;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "MySQL",
   type = "STREAMSETS_MYSQL",
   description = "Connects to MySQL",
   version = 1,
   upgraderDef = "upgrader/MySQLConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(JdbcConnectionGroups.class)
public class MySQLConnection extends AbstractJdbcConnection {
   public static final String TYPE = "STREAMSETS_MYSQL";

   public String toString() {
      return "MysqlSourceConfig{connection string='" + this.connectionString + '\'' + ", username='" + this.username + '\'' + ", password='**********'" + '}';
   }
}
