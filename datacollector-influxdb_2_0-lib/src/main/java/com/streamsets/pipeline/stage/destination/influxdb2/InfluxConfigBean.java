package com.streamsets.pipeline.stage.destination.influxdb2;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.influxdb2.Influx2Connection;

public class InfluxConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_INFLUX2",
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
   public Influx2Connection connection = new Influx2Connection();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Bucket",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String bucket = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Create Bucket",
      description = "Creates a new bucket with the specified name if it does not already exist",
      defaultValue = "false",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean autoCreate = false;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Retention Time",
      min = 0L,
      max = 2147483647L,
      description = "Retention time in seconds of the created bucket. Use 0 to retain it indefinitely.",
      defaultValue = "3600",
      displayPosition = 51,
      dependsOn = "autoCreate",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int retentionTime;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Organization",
      description = "Organization where the bucket is",
      displayPosition = 39,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String organization = "";
   @ConfigDefBean
   public GenericRecordConverterConfigBean fieldMapping = new GenericRecordConverterConfigBean();
}
