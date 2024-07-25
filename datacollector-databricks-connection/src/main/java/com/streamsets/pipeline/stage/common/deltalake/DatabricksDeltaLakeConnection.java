package com.streamsets.pipeline.stage.common.deltalake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@ConfigGroups(DatabricksDeltaLakeGroups.class)
@ConnectionDef(
   label = "Databricks Delta Lake",
   type = "STREAMSETS_DATABRICKS_DELTA_LAKE",
   description = "Connects to Databricks Delta Lake",
   version = 1,
   upgraderDef = "upgrader/com.streamsets.pipeline.stage.common.deltalake.DatabricksDeltaLakeConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@LimitedPrivate
@Unstable
public class DatabricksDeltaLakeConnection {
   public static final String TYPE = "STREAMSETS_DATABRICKS_DELTA_LAKE";
   public static final String JDBC_DEFAULT = "jdbc:databricks://<server-hostname>:443/default;transportMode=http;ssl=1;httpPath=sql/protocolv1/o/0/xxxx-xxxxxx-xxxxxxxx;AuthMech=3;";
   public static final String DATABRICKS_DRIVER_NAME = "com.databricks.client.jdbc.Driver";
   @ConfigDef(
      required = true,
      defaultValue = "jdbc:databricks://<server-hostname>:443/default;transportMode=http;ssl=1;httpPath=sql/protocolv1/o/0/xxxx-xxxxxx-xxxxxxxx;AuthMech=3;",
      type = Type.STRING,
      label = "JDBC URL",
      description = "JDBC URL to connect to the Databricks cluster",
      displayPosition = 20,
      group = "#0"
   )
   public String connectionString;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Token",
      description = "User token to connect to the Databricks cluster",
      displayPosition = 45,
      group = "#0"
   )
   public CredentialValue password;
}
