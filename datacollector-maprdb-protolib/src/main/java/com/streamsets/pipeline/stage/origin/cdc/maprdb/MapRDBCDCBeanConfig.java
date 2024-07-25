package com.streamsets.pipeline.stage.origin.cdc.maprdb;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.HashMap;
import java.util.Map;

public class MapRDBCDCBeanConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "streamsetsDataCollector",
      label = "Consumer Group",
      description = "Consumer Group",
      displayPosition = 20,
      group = "MAPR"
   )
   public String consumerGroup;
   @ConfigDef(
      required = true,
      type = Type.MAP,
      defaultValue = "{ \"/stream:topic\": \"table\" }",
      label = "Topic List",
      description = "List of MapR Streams topics to consume. The Streams CDC topics typically follow the pattern /<stream_name>:<topic_name>. Table name is required for each topic.",
      displayPosition = 30,
      group = "MAPR"
   )
   public Map topicTableList = new HashMap();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of threads to allocate for consuming all topics",
      displayPosition = 50,
      group = "MAPR"
   )
   public int numberOfThreads;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Match Size (records)",
      description = "Maximum number of records per batch",
      displayPosition = 60,
      group = "MAPR"
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "2000",
      label = "Batch Wait Time (ms)",
      description = "Max time to wait for data before sending a partial or empty batch",
      displayPosition = 70,
      group = "MAPR"
   )
   public int batchWaitTime;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "MapR Streams Configuration",
      description = "Additional MapR Streams properties to pass to the underlying Kafka consumer",
      displayPosition = 80,
      group = "MAPR"
   )
   public Map<String, String> streamsOptions;
}
