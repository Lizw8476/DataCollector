package com.streamsets.pipeline.stage.destination.eventhubs;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.eventhubs.DestinationDataFormatChooserValues;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class EventHubProducerConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Event Hub payload data format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DestinationDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;

   public EventHubProducerConfigBean() {
      this.dataFormat = DataFormat.JSON;
   }
}
