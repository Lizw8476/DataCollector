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
   label = "SQLServer",
   type = "STREAMSETS_SQLSERVER",
   description = "Connects to SQLServer",
   version = 1,
   upgraderDef = "upgrader/SQLServerConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(JdbcConnectionGroups.class)
public class SQLServerConnection extends AbstractJdbcConnection {
   public static final String TYPE = "STREAMSETS_SQLSERVER";
}
