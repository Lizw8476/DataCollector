package com.streamsets.pipeline.stage.origin.sqs;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.common.sqs.AwsSqsConnection;
import java.util.List;

public class SqsConsumerConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AWS_SQS",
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
   public AwsSqsConnection connection;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Specify Queue URL directly",
      description = "Allows specifying URL instead of prefix which disables validation of existence.",
      displayPosition = 105,
      group = "SQS",
      displayMode = DisplayMode.BASIC
   )
   public boolean specifyQueueURL;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Queue Name Prefixes",
      description = "The name prefixes of queues to fetch messages from. All unique queue names having these prefixes will be assigned to all available threads in a round-robin fashion.",
      displayPosition = 110,
      dependsOn = "specifyQueueURL",
      triggeredByValue = {"false"},
      group = "SQS",
      displayMode = DisplayMode.BASIC
   )
   public List queuePrefixes;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Queue URLs",
      description = "The URLs of the queues",
      displayPosition = 110,
      dependsOn = "specifyQueueURL",
      triggeredByValue = {"true"},
      group = "SQS",
      displayMode = DisplayMode.BASIC
   )
   public List queueUrls;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Number of Messages per Request",
      description = "The max number of messages that should be retrieved per request.",
      displayPosition = 120,
      group = "SQS",
      displayMode = DisplayMode.ADVANCED,
      min = 1L
   )
   public int numberOfMessagesPerRequest;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (messages)",
      description = "Max number of records per batch.",
      displayPosition = 160,
      group = "SQS",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Wait Time (ms)",
      description = "The maximum time a partial batch will remain open before being flushed (milliseconds).",
      displayPosition = 170,
      group = "SQS",
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      max = 2147483647L
   )
   public long maxBatchTimeMs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "${runtime:availableProcessors()}",
      label = "Max Threads",
      description = "Maximum number of record processing threads to spawn.",
      displayPosition = 190,
      group = "SQS",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int numThreads;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Poll Wait Time (Seconds)",
      description = "Maximum length of time to wait for messages to arrive when polling before returning an empty response. Provides long polling functionality. Leave as -1 to not set parameter (and thus not use long polling).",
      displayPosition = 190,
      group = "SQS",
      displayMode = DisplayMode.ADVANCED,
      min = -1L,
      max = 20L
   )
   public int pollWaitTimeSeconds;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "BASIC",
      label = "SQS Message Attribute Level",
      description = "Level of SQS message metadata and attributes to include as SDC record attributes.",
      displayPosition = 200,
      displayMode = DisplayMode.ADVANCED,
      group = "SQS"
   )
   @ValueChooserModel(SqsAttributesOptionChooserValues.class)
   public SqsAttributesOption sqsAttributesOption;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "Include SQS Sender Attributes",
      description = "Required for any sender attributes that you want to include as record header attributes.",
      displayPosition = 210,
      dependsOn = "sqsAttributesOption",
      triggeredByValue = {"ALL"},
      displayMode = DisplayMode.ADVANCED,
      group = "SQS"
   )
   public List sqsMessageAttributeNames;
}
