package com.streamsets.pipeline.stage.common.mongodb;

import com.mongodb.MongoClientOptions;
import com.mongodb.ReadPreference;
import com.mongodb.WriteConcern;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import java.util.List;

public class MongoDBConfig {
   public static final String CONFIG_PREFIX = "configBean.";
   public static final String MONGO_CONFIG_PREFIX = "configBean.mongoConfig.";
   public static final String MONGO_CONNECTION_PREFIX = "configBean.mongoConfig.connection.";
   public static final int MONGO_DEFAULT_PORT = 27017;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_MONGODB",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "MONGODB",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"MONGODB", "CREDENTIALS", "ADVANCED"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public MongoDBConnection connection;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable Single Mode",
      description = "Connects to the first MongoDB server in the connection string",
      displayPosition = 11,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   public boolean isSingleMode;
   @ConfigDef(
      type = Type.STRING,
      label = "Database",
      required = true,
      group = "MONGODB",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String database;
   @ConfigDef(
      type = Type.STRING,
      label = "Collection",
      required = true,
      group = "MONGODB",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String collection;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Connections Per Host",
      description = "Sets the maximum number of connections per host",
      defaultValue = "100",
      required = false,
      group = "ADVANCED",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED
   )
   public int connectionsPerHost = 100;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Min Connections Per Host",
      description = "Sets the minimum number of connections per host",
      defaultValue = "0",
      required = false,
      group = "ADVANCED",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public int minConnectionsPerHost = 0;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Connect Timeout [ms]",
      description = "Sets the connection timeout",
      defaultValue = "10000",
      required = false,
      group = "ADVANCED",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int connectTimeout = 10000;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Connection Idle Time [ms]",
      description = "Sets the maximum idle time for a pooled connection",
      defaultValue = "0",
      required = false,
      group = "ADVANCED",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int maxConnectionIdleTime = 0;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Connection Life Time [ms]",
      description = "Sets the maximum life time for a pooled connection",
      defaultValue = "0",
      required = false,
      group = "ADVANCED",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int maxConnectionLifeTime = 0;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Wait Time [ms]",
      description = "Sets the maximum time that a thread will block waiting for a connection",
      defaultValue = "120000",
      required = false,
      group = "ADVANCED",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int maxWaitTime = 120000;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Server Selection Timeout [ms]",
      description = "Sets the server selection timeout in milliseconds, which defines how long the driver will wait for server selection to succeed before throwing an exception",
      defaultValue = "30000",
      required = false,
      group = "ADVANCED",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int serverSelectionTimeout = 30000;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Threads Allowed To Block For Connection Multiplier",
      defaultValue = "5",
      required = false,
      group = "ADVANCED",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED
   )
   public int threadsAllowedToBlockForConnectionMultiplier = 5;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Heartbeat Frequency",
      description = "Sets the heartbeat frequency",
      defaultValue = "10000",
      required = false,
      group = "ADVANCED",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED
   )
   public int heartbeatFrequency = 10000;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Min Heartbeat Frequency",
      description = "Sets the minimum heartbeat frequency",
      defaultValue = "500",
      required = false,
      group = "ADVANCED",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED
   )
   public int minHeartbeatFrequency = 500;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Heartbeat Connect Timeout [ms]",
      description = "Sets the connect timeout for connections used for the cluster heartbeat",
      defaultValue = "20000",
      required = false,
      group = "ADVANCED",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int heartbeatConnectTimeout = 20000;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Heartbeat Socket Timeout [ms]",
      description = "Sets the socket timeout for connections used for the cluster heartbeat",
      defaultValue = "20000",
      required = false,
      group = "ADVANCED",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int heartbeatSocketTimeout = 20000;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Local Threshold",
      description = "Sets the local threshold",
      defaultValue = "15",
      required = false,
      group = "ADVANCED",
      displayPosition = 130,
      displayMode = DisplayMode.ADVANCED
   )
   public int localThreshold = 15;
   @ConfigDef(
      type = Type.STRING,
      label = "Required Replica Set Name",
      description = "Sets the required replica set name for the cluster",
      defaultValue = "",
      required = false,
      group = "ADVANCED",
      displayPosition = 140,
      displayMode = DisplayMode.ADVANCED
   )
   public String requiredReplicaSetName = "";
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "Cursor Finalizer Enabled",
      description = "Sets whether cursor finalizers are enabled",
      defaultValue = "true",
      required = false,
      group = "ADVANCED",
      displayPosition = 150,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean cursorFinalizerEnabled = true;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "Socket Keep Alive",
      description = "Sets whether socket keep alive is enabled",
      defaultValue = "false",
      required = false,
      group = "ADVANCED",
      displayPosition = 160,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean socketKeepAlive = false;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Socket Timeout [ms]",
      description = "Sets the socket timeout",
      defaultValue = "0",
      required = false,
      group = "ADVANCED",
      displayPosition = 170,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int socketTimeout = 0;

   public MongoDBManager getMongoDB(Stage.Context context, List issues, ReadPreference readPreference, WriteConcern writeConcern) {
      List credentials;
      try {
         credentials = MongoDBUtil.createCredentials(this.connection, this.connection.authSource.isEmpty() ? this.database : this.connection.authSource);
      } catch (StageException var7) {
         issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.connectionString", Errors.MONGODB_34, new Object[]{var7.toString()}));
         return null;
      }

      MongoClientOptions.Builder optionBuilder = (new MongoClientOptions.Builder()).connectionsPerHost(this.connectionsPerHost).connectTimeout(this.connectTimeout).cursorFinalizerEnabled(this.cursorFinalizerEnabled).heartbeatConnectTimeout(this.heartbeatConnectTimeout).heartbeatFrequency(this.heartbeatFrequency).heartbeatSocketTimeout(this.heartbeatSocketTimeout).localThreshold(this.localThreshold).maxConnectionIdleTime(this.maxConnectionIdleTime).maxConnectionLifeTime(this.maxConnectionLifeTime).maxWaitTime(this.maxWaitTime).minConnectionsPerHost(this.minConnectionsPerHost).minHeartbeatFrequency(this.minHeartbeatFrequency).serverSelectionTimeout(this.serverSelectionTimeout).socketKeepAlive(this.socketKeepAlive).socketTimeout(this.socketTimeout).sslEnabled(this.connection.sslEnabled).sslInvalidHostNameAllowed(this.connection.sslInvalidHostNameAllowed).threadsAllowedToBlockForConnectionMultiplier(this.threadsAllowedToBlockForConnectionMultiplier);
      if (!this.requiredReplicaSetName.isEmpty()) {
         optionBuilder = optionBuilder.requiredReplicaSetName(this.requiredReplicaSetName);
      }

      if (readPreference != null) {
         optionBuilder = optionBuilder.readPreference(readPreference);
      }

      if (writeConcern != null) {
         optionBuilder = optionBuilder.writeConcern(writeConcern);
      }

      return new MongoDBManager(context, issues, this.connection.connectionString, credentials, optionBuilder, this.isSingleMode);
   }
}
