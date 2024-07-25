package com.streamsets.pipeline.lib.connection.cassandra;

import com.datastax.driver.core.ProtocolVersion;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.util.ArrayList;
import java.util.List;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Cassandra",
   type = "STREAMSETS_CASSANDRA",
   description = "Connects to Cassandra",
   version = 1,
   upgraderDef = "upgrader/CassandraConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(CassandraConnectionGroups.class)
public class CassandraConnection {
   public static final String TYPE = "STREAMSETS_CASSANDRA";
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "[\"localhost\"]",
      label = "Cassandra Contact Points",
      description = "Hostnames of Cassandra nodes to use as contact points. To ensure a connection, enter several.",
      displayPosition = 10,
      group = "CASSANDRA"
   )
   public List contactPoints = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "9042",
      label = "Cassandra Port",
      description = "Port number to use when connecting to Cassandra nodes",
      displayPosition = 20,
      group = "CASSANDRA"
   )
   public int port = 9042;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Authentication Provider",
      defaultValue = "NONE",
      displayPosition = 30,
      group = "CASSANDRA"
   )
   @ValueChooserModel(AuthenticatorClassChooserValues.class)
   public AuthProviderOption authProviderOption;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Protocol Version",
      description = "If unsure which setting to use, refer to: https://datastax.github.io/java-driver/manual/native_protocol",
      displayPosition = 40,
      group = "CASSANDRA"
   )
   @ValueChooserModel(ProtocolVersionChooserValues.class)
   public ProtocolVersion protocolVersion;
   @ConfigDefBean(
      groups = {"CREDENTIALS"},
      dependencies = {@Dependency(
   configName = "authProviderOption",
   triggeredByValues = {"PLAINTEXT", "DSE_PLAINTEXT"}
)}
   )
   public CredentialsConfig credentialsConfig;
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfig;

   public CassandraConnection() {
      this.authProviderOption = AuthProviderOption.NONE;
      this.credentialsConfig = new CredentialsConfig();
      this.tlsConfig = new TlsConfigBean();
   }
}
