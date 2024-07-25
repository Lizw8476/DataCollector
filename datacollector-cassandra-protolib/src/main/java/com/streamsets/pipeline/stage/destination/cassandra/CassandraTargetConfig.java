package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.BatchStatement;
import com.datastax.driver.core.ConsistencyLevel;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.cassandra.CassandraConnection;
import java.util.List;

public class CassandraTargetConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_CASSANDRA",
      label = "Connection",
      displayPosition = -500,
      group = "#0",
      defaultValue = "MANUAL"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public CassandraConnection connection = new CassandraConnection();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LZ4",
      label = "Compression",
      description = "Optional compression for transport-level requests and responses.",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA"
   )
   @ValueChooserModel(CompressionChooserValues.class)
   public CassandraCompressionCodec compression;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Enable Batches",
      description = "Enables the use of Cassandra batches",
      displayPosition = 51,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA"
   )
   public boolean enableBatches;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      min = 1L,
      max = 2147483647L,
      label = "Write Timeout",
      description = "The timeout for each write request (in milliseconds)",
      displayPosition = 52,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA",
      dependsOn = "enableBatches",
      triggeredByValue = {"false"}
   )
   public int writeTimeout;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LOGGED",
      label = "Batch Type",
      description = "Un-logged batches do not use the Cassandra distributed batch log and as such as nonatomic.",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA",
      dependsOn = "enableBatches",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(BatchTypeChooserValues.class)
   public BatchStatement.Type batchType;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "65535",
      min = 1L,
      max = 65535L,
      label = "Max Batch Size",
      description = "Maximum statements to batch prior to submission.",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA",
      dependsOn = "enableBatches",
      triggeredByValue = {"true"}
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Fully Qualified Table Name",
      description = "Table write to, e.g. <keyspace>.<table_name>",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "CASSANDRA"
   )
   public String qualifiedTableName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Field to Column Mapping",
      description = "Fields to map to Cassandra columns. To avoid errors, field data types must match.",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "CASSANDRA"
   )
   @ListBeanModel
   public List columnNames;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      min = 1L,
      max = 2147483647L,
      label = "Connection Timeout",
      description = "The connection timeout (in milliseconds)",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA"
   )
   public int connectionTimeout;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      min = 1L,
      max = 2147483647L,
      label = "Socket Read Timeout",
      description = "Socket read timeout (in milliseconds)",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA"
   )
   public int readTimeout;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LOCAL_ONE",
      label = "Consistency Level",
      description = "The consistency level to use for queries",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA"
   )
   @ValueChooserModel(ConsistencyLevelChooserValues.class)
   public ConsistencyLevel consistencyLevel;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Log Slow Queries",
      description = "Enables the logging of slow queries. Note that the logger for com.datastax.driver.core.QueryLogger.SLOW must be set to either DEBUG or TRACE.",
      displayPosition = 130,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA"
   )
   public boolean logSlowQueries;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      min = 1L,
      label = "Slow Query Logging Threshold",
      description = "The threshold (in milliseconds) to consider a query slow",
      displayPosition = 140,
      displayMode = DisplayMode.ADVANCED,
      group = "CASSANDRA",
      dependsOn = "logSlowQueries",
      triggeredByValue = {"true"}
   )
   public long slowQueryThreshold;

   public CassandraTargetConfig() {
      this.compression = CassandraCompressionCodec.LZ4;
      this.enableBatches = true;
      this.writeTimeout = 5000;
      this.batchType = com.datastax.driver.core.BatchStatement.Type.LOGGED;
      this.maxBatchSize = 65535;
      this.connectionTimeout = 5000;
      this.readTimeout = 5000;
      this.consistencyLevel = ConsistencyLevel.LOCAL_ONE;
      this.logSlowQueries = false;
      this.slowQueryThreshold = 5000L;
   }
}
