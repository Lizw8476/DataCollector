package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.influxdb.InfluxConnection;
import org.influxdb.InfluxDB;

public class InfluxConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_INFLUX",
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
   public InfluxConnection connection = new InfluxConnection();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Database Name",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String dbName = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Auto-create Database",
      description = "Automatically create a new database with the specified name if it does not already exist.",
      defaultValue = "false",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean autoCreate = false;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Retention Policy",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String retentionPolicy = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Consistency Level",
      defaultValue = "ALL",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(ConsistencyLevelChooserValues.class)
   public InfluxDB.ConsistencyLevel consistencyLevel;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Record Mapping",
      description = "Converters take incoming records and transform them to an InfluxDB measurement.",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(RecordConverterChooserValues.class)
   public RecordConverterType recordConverterType;
   @ConfigDefBean
   public GenericRecordConverterConfigBean fieldMapping = new GenericRecordConverterConfigBean();
}
