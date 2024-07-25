package com.streamsets.pipeline.stage.processor.mapper;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.processor.expression.ELSupport;

public class FieldMapperProcessorConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Operate On",
      description = "Controls whether this mapper will operate on field paths, names, or values.",
      defaultValue = "FIELD_VALUES",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "MAPPER"
   )
   @ValueChooserModel(OperateOnChooserValues.class)
   public OperateOn operateOn;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Conditional Expression",
      description = "An expression that controls whether the mapper should apply to any particular field in the inputrecord. Leave this blank to apply the mapping to all fields in the record (unconditionally).",
      displayPosition = 200,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, FieldEL.class, ELSupport.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "MAPPER"
   )
   public String conditionalExpression;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${f:value()}",
      label = "Mapping Expression",
      description = "The expression that transforms the field path, name, or value.",
      displayPosition = 300,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, FieldEL.class, ELSupport.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "MAPPER"
   )
   public String mappingExpression;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${fields}",
      label = "Aggregation Expression",
      description = "An expression that controls how to aggregate the results, if multiple fields map to the same path.  The results will be available in a variable called \"fields\".",
      displayPosition = 300,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, FieldEL.class, ELSupport.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "MAPPER",
      dependsOn = "operateOn",
      triggeredByValue = {"FIELD_PATHS"}
   )
   public String aggregationExpression;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Structure Change Allowed",
      description = "Allows changing the structure of the record, by adding new fields, changing types, etc.",
      displayPosition = 400,
      displayMode = DisplayMode.BASIC,
      group = "MAPPER",
      dependsOn = "operateOn",
      triggeredByValue = {"FIELD_PATHS", "FIELD_NAMES"}
   )
   public boolean structureChangeAllowed = true;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Create New Paths",
      description = "Allows creating new paths when necessary. When disabled, new paths generate errors.",
      displayPosition = 500,
      displayMode = DisplayMode.BASIC,
      group = "MAPPER",
      dependsOn = "operateOn",
      triggeredByValue = {"FIELD_PATHS"}
   )
   public boolean createFieldPath = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Append List Values",
      description = "When multiple fields map to an existing list field, appends the fields to the list. When disabled, existing fields are removed before mapping the new fields to the list.",
      displayPosition = 600,
      displayMode = DisplayMode.BASIC,
      group = "MAPPER",
      dependsOn = "operateOn",
      triggeredByValue = {"FIELD_PATHS", "FIELD_NAMES"}
   )
   public boolean appendListValues = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Maintain Original Paths",
      description = "When a field is mapped to a new location (either name or path), it is removed unless this property is set.",
      displayPosition = 700,
      displayMode = DisplayMode.BASIC,
      group = "MAPPER",
      dependsOn = "operateOn",
      triggeredByValue = {"FIELD_PATHS", "FIELD_NAMES"}
   )
   public boolean maintainOriginalPaths = false;
}
