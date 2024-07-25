package com.streamsets.pipeline.stage.origin.kinesis;

import com.amazonaws.services.kinesis.clientlibrary.lib.worker.InitialPositionInStream;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.lib.kinesis.AwsCloudWatchConnection;
import com.streamsets.pipeline.stage.lib.kinesis.AwsDynamoDBConnection;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisStreamConfigBean;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.HashMap;
import java.util.Map;

public class KinesisConsumerConfigBean extends KinesisStreamConfigBean {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Application Name",
      description = "Kinesis equivalent of a Kafka Consumer Group",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String applicationName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Initial Position",
      defaultValue = "LATEST",
      description = "When using a new application name, whether to get only new messages, or read from the oldest.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(InitialPositionInStreamChooserValues.class)
   public InitialPositionInStream initialPositionInStream;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      min = 0L,
      label = "Initial Timestamp",
      defaultValue = "",
      description = "Timestamp in milliseconds to set when using AT_TIMESTAMP for the initial position in a stream",
      dependsOn = "initialPositionInStream",
      triggeredByValue = {"AT_TIMESTAMP"},
      displayPosition = 45,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public long initialTimestamp;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data format to use when receiving records from Kinesis",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (messages)",
      description = "Max number of records per batch. Kinesis will not return more than 2MB/s/shard.",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Read Interval (ms)",
      description = "Time KCL should wait between requests per shard. Cannot be set below 200ms. >250ms recommended.",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 200L,
      max = 2147483647L
   )
   public long idleTimeBetweenReads;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "${runtime:availableProcessors()}",
      label = "Max Threads",
      description = "Maximum number of record processing threads to spawn",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 1L,
      max = 2147483647L
   )
   public int maxRecordProcessors;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Kinesis Configuration",
      description = "Additional Kinesis properties to pass to Kinesis",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public Map kinesisConsumerConfigs = new HashMap();
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Throttle Wait Time",
      description = "Milliseconds to wait after Kinesis throttles the read before attempting to checkpoint again",
      displayPosition = 5050,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      min = 0L,
      max = 2147483647L
   )
   public int throttleWaitTime;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Throttle Max Retries",
      description = "Maximum number of times to retry checkpointing after Kinesis throttles the read",
      displayPosition = 5060,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      min = 0L,
      max = 2147483647L
   )
   public int throttleMaxRetries;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Use a different connection for DynamoDB",
      description = "Select if you want to specify a different connection for DynamoDB than for Kinesis",
      defaultValue = "false",
      displayPosition = -90,
      displayMode = DisplayMode.BASIC,
      dependsOn = "connection.region",
      triggeredByValue = {"OTHER"},
      group = "#0"
   )
   public boolean useDynamoDBEndpoint;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "useDynamoDBEndpoint",
   triggeredByValues = {"true"}
)}
   )
   public AwsDynamoDBConnection dynamoDBConnection;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Use a different connection for CloudWatch",
      description = "Select if you want to specify a different connection for CloudWatch than for Kinesis",
      defaultValue = "false",
      displayPosition = -75,
      displayMode = DisplayMode.BASIC,
      dependsOn = "connection.region",
      triggeredByValue = {"OTHER"},
      group = "#0"
   )
   public boolean useCloudWatchEndpoint;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "useCloudWatchEndpoint",
   triggeredByValues = {"true"}
)}
   )
   public AwsCloudWatchConnection cloudWatchConnection;
   @ConfigDefBean(
      groups = {"LEASE_TABLE"}
   )
   public LeaseTableConfig leaseTable = new LeaseTableConfig();
}
