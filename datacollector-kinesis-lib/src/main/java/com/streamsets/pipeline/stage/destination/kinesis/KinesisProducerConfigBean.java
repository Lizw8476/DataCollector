package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisStreamConfigBean;
import java.util.Map;

public class KinesisProducerConfigBean extends KinesisStreamConfigBean {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data format to use when receiving records from Kinesis",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "RANDOM",
      label = "Partitioning Strategy",
      description = "Partitioning strategy for partition key generation",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(PartitionStrategyChooserValues.class)
   public PartitionStrategy partitionStrategy;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${0}",
      label = "Partition Expression",
      description = "EL that is used to evaluate the partitionKey when producing messages.",
      displayPosition = 45,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "partitionStrategy",
      triggeredByValue = {"EXPRESSION"},
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String partitionExpression;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Kinesis Producer Configuration",
      description = "Additional Kinesis Producer properties to set.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public Map<String, String> producerConfigs;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Preserve Record Order",
      defaultValue = "false",
      description = "Enabling this option will guarantee records will be written in-order to the stream. However, enabling this option will disable batching and comes at the expense of throughput.",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean preserveOrdering;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Enable Record Aggregation",
      defaultValue = "false",
      description = "Enabling this option allows multiple records to be stored within a single Kinesis Data Streams record, increasing producer throughput.",
      displayPosition = 65,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "preserveOrdering",
      triggeredByValue = {"false"},
      group = "#0"
   )
   public boolean enableAggregation;
}
