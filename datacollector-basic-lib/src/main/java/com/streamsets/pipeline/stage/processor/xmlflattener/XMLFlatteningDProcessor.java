package com.streamsets.pipeline.stage.processor.xmlflattener;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 3,
   label = "XML Flattener",
   description = "Flatten XML data into fields of a record",
   upgrader = XMLFlatteningProcessorUpgrader.class,
   upgraderDef = "upgrader/XMLFlatteningDProcessor.yaml",
   icon = "xmlparser.png",
   onlineHelpRefUrl = "index.html?contextID=task_pmb_l55_sv"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class XMLFlatteningDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Flatten",
      description = "The field containing XML to flatten.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fromField;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Keep Original Fields",
      description = "Whether all fields in original record should be kept. If this is set, the root field of the record must be a Map or List Map.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public boolean keepOriginalFields;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Overwrite Existing Fields",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "XML",
      dependsOn = "keepOriginalFields",
      triggeredByValue = {"true"}
   )
   public boolean newFieldOverwrites;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Output Field",
      description = "Output field into which the XML will be flattened. Use empty value to write directly to root of the record.",
      displayPosition = 35,
      displayMode = DisplayMode.BASIC,
      group = "XML",
      dependsOn = "keepOriginalFields",
      triggeredByValue = {"true"}
   )
   public String outputField;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Record Delimiter",
      description = "XML element used to delimit records. If this is not specified, only a single record is generated.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public String recordDelimiter;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = ".",
      label = "Field Delimiter",
      description = "The string used to separate entity names in the flattened field names.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public String fieldDelimiter;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "#",
      label = "Attribute Delimiter",
      description = "The string used to separate attributes in the flattened field names.",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public String attrDelimiter;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Attributes",
      description = "Whether attributes of elements should be ignored.",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public boolean ignoreAttributes;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Namespace URI",
      description = "Whether namespace URIs should be ignored.",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public boolean ignoreNamespace;

   protected Processor createProcessor() {
      return new XMLFlatteningProcessor(this.fromField, this.keepOriginalFields, this.newFieldOverwrites, this.outputField, this.recordDelimiter, this.fieldDelimiter, this.attrDelimiter, this.ignoreAttributes, this.ignoreNamespace);
   }
}
