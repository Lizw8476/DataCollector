package com.streamsets.pipeline.stage.origin.eventhubs;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.eventhubs.DataFormatChooserValues;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

public class EventHubConsumerConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Event Hub payload data format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "$Default",
      label = "Consumer Group",
      description = "The consumer group name that this receiver should be grouped under",
      displayPosition = 100,
      group = "EVENT_HUB"
   )
   public String consumerGroup = "$default";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${pipeline:id()}",
      label = "Event Processor Prefix",
      description = "Enter a prefix unique to the pipeline. Used when communicating with Azure Event Hub.",
      displayPosition = 110,
      group = "EVENT_HUB"
   )
   public String hostNamePrefix;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Storage Account Name",
      description = "",
      displayPosition = 120,
      group = "EVENT_HUB"
   )
   public String storageAccountName;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Storage Account Key",
      description = "",
      displayPosition = 130,
      group = "EVENT_HUB"
   )
   public CredentialValue storageAccountKey;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Container Name",
      description = "Used to store offset information. You must use a separate container for each pipeline.",
      displayPosition = 140,
      group = "EVENT_HUB"
   )
   public String storageContainerName;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Max Threads",
      description = "Maximum number of record processing threads to spawn",
      displayPosition = 150,
      group = "EVENT_HUB",
      min = 1L,
      max = 2147483647L
   )
   public int maxThreads;
}
