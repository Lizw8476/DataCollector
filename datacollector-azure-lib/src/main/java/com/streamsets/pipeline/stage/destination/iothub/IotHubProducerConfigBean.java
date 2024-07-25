package com.streamsets.pipeline.stage.destination.iothub;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.eventhubs.DestinationDataFormatChooserValues;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class IotHubProducerConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data format to use when writing records to Azure IoT Hub",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DestinationDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "IoT Hub Name",
      defaultValue = "",
      description = "",
      displayPosition = 10,
      group = "IOT_HUB"
   )
   public String iotHubName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Device ID",
      defaultValue = "",
      description = "",
      displayPosition = 20,
      group = "IOT_HUB"
   )
   public String deviceId;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Shared Access Key",
      defaultValue = "",
      description = "Shared Access Primary Key string associated with the policy",
      displayPosition = 30,
      group = "IOT_HUB"
   )
   public CredentialValue sasKey;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Request Time (sec)",
      defaultValue = "300",
      description = "Maximum time to wait for each batch request completion.",
      displayPosition = 40,
      group = "IOT_HUB"
   )
   public long maxRequestCompletionSecs;

   public IotHubProducerConfigBean() {
      this.dataFormat = DataFormat.JSON;
      this.iotHubName = "";
      this.deviceId = "";
      this.sasKey = () -> {
         return "";
      };
      this.maxRequestCompletionSecs = 300L;
   }
}
