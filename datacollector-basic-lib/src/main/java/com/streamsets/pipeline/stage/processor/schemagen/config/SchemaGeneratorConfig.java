package com.streamsets.pipeline.stage.processor.schemagen.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;

public class SchemaGeneratorConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "AVRO",
      label = "Schema Type",
      description = "Type of schema that should be generated.",
      group = "SCHEMA",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(SchemaTypeValueChooser.class)
   public SchemaType schemaType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Schema name",
      description = "Name of the schema that will be generated.",
      group = "SCHEMA",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String schemaName;
   @ConfigDefBean(
      groups = {"AVRO"},
      dependencies = {@Dependency(
   configName = "schemaType",
   triggeredByValues = {"AVRO"}
)}
   )
   public AvroSchemaGeneratorConfig avroSchemaGeneratorConfig;
   @ConfigDefBean(
      groups = {"PARQUET"},
      dependencies = {@Dependency(
   configName = "schemaType",
   triggeredByValues = {"PARQUET"}
)}
   )
   public ParquetSchemaGeneratorConfig parquetSchemaGeneratorConfig;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable Cache",
      description = "Rather then calculating schema for each individual record, cache schema and re-use it for the logicallysame records.",
      group = "ADVANCED",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean enableCache;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "50",
      label = "Cache Size",
      description = "Number of schemas that will be held at memory at one time.",
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "enableCache",
   triggeredByValues = {"true"}
)},
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public int cacheSize;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Cache Key Expression",
      description = "Expression used to create cache key. Generator assumes that records with the same evaluated key will always share the same schema.",
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "enableCache",
   triggeredByValues = {"true"}
)},
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED
   )
   public String cacheKeyExpression;

   public SchemaGeneratorConfig() {
      this.schemaType = SchemaType.AVRO;
      this.cacheSize = 50;
   }
}
