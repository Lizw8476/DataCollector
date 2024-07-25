package com.streamsets.pipeline.stage.processor.fieldorder.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.Collections;
import java.util.List;

public class OrderConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Order",
      description = "List of fields in the desired order",
      group = "ORDER",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel
   public List fields;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LIST_MAP",
      label = "Output Type",
      description = "Type of the output parent field",
      group = "ORDER",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(OutputTypeChooserValues.class)
   public OutputType outputType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Missing Fields",
      description = "Action to perform if the record doesn't have all the fields specified in the order list",
      group = "ORDER",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(MissingFieldActionChooserValues.class)
   public MissingFieldAction missingFieldAction;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Default Value",
      description = "Default value to be inserted for missing fields",
      dependencies = {@Dependency(
   configName = "missingFieldAction",
   triggeredByValues = {"USE_DEFAULT"}
)},
      group = "ORDER",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public String defaultValue;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Default Type",
      description = "Data type of the default value",
      dependencies = {@Dependency(
   configName = "missingFieldAction",
   triggeredByValues = {"USE_DEFAULT"}
)},
      group = "ORDER",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(DataTypeChooserValues.class)
   public DataType dataType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Extra Fields",
      description = "Action to perform if the record has additional fields that weren't specified in the order list",
      group = "ORDER",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(ExtraFieldActionValueChooser.class)
   public ExtraFieldAction extraFieldAction;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Discard Fields",
      description = "List of fields that should be discarded if they appear in the source record",
      dependencies = {@Dependency(
   configName = "extraFieldAction",
   triggeredByValues = {"TO_ERROR"}
)},
      group = "ORDER",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel
   public List discardFields;

   public OrderConfigBean() {
      this.outputType = OutputType.LIST_MAP;
      this.missingFieldAction = MissingFieldAction.TO_ERROR;
      this.extraFieldAction = ExtraFieldAction.TO_ERROR;
      this.discardFields = Collections.emptyList();
   }
}
