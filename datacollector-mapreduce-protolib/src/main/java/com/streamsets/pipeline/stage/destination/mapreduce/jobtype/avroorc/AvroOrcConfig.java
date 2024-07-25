package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroorc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class AvroOrcConfig {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "ORC Batch Size",
      description = "Number of records that will be written per ORC writer batch.",
      defaultValue = "100000",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "AVRO_ORC",
      dependsOn = "jobType^",
      triggeredByValue = {"AVRO_ORC"}
   )
   public int orcBatchSize = 100000;
}
