package com.streamsets.pipeline.stage.lib.kinesis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class KinesisFirehoseConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AWS_KINESIS_FIREHOSE",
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
   public AwsKinesisFirehoseConnection connection;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Stream Name",
      displayPosition = -90,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String streamName;
}
