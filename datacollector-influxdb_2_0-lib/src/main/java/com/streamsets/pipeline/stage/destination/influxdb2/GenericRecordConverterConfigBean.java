package com.streamsets.pipeline.stage.destination.influxdb2;

import com.influxdb.client.domain.WritePrecision;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.List;

public class GenericRecordConverterConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Measurement Field",
      description = "Field containing the measurement name",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String measurementField = "";
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Time Field",
      description = "Field containing a timestamp value. Leave blank to use the current system time.",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String timeField = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Write Precision",
      description = "Precision of the value in the time field",
      defaultValue = "MS",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(WritePrecisionChooserValues.class)
   public WritePrecision writePrecision;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Tag Fields",
      description = "Fields to use as tag keys and values",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @FieldSelectorModel
   public List tagFields = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Value Fields",
      description = "Fields to use as measurement field key and field value pairs",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @FieldSelectorModel
   public List valueFields = new ArrayList();
}
