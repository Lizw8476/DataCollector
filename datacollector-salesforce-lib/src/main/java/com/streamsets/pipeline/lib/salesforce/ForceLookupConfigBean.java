package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MissingValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;
import java.util.List;

public class ForceLookupConfigBean extends LegacyForceInputConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "QUERY",
      label = "Lookup Mode",
      description = "Lookup records by a SOQL Query or by the Salesforce record ID.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   @ValueChooserModel(LookupModeChooserValues.class)
   public LookupMode lookupMode;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      defaultValue = "",
      label = "SOQL Query",
      description = "SELECT <field>, ... FROM <object name> WHERE <field> <operator> <expression>",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "lookupMode",
      triggeredByValue = {"QUERY"},
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public String soqlQuery;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Bulk API",
      description = "If enabled, records will be read and written via the Salesforce Bulk API, otherwise, the Salesforce SOAP API will be used.",
      displayPosition = 72,
      displayMode = DisplayMode.BASIC,
      dependsOn = "lookupMode",
      triggeredByValue = {"QUERY"},
      group = "QUERY"
   )
   public boolean useBulkAPI;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Id Field",
      description = "The field in the record containing the Salesforce record ID for lookup",
      defaultValue = "",
      dependsOn = "lookupMode",
      triggeredByValue = {"RETRIEVE"},
      displayPosition = 75,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String idField = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Salesforce Fields",
      description = "Comma-separated list of Salesforce fields to retrieve for each record",
      defaultValue = "",
      dependsOn = "lookupMode",
      triggeredByValue = {"RETRIEVE"},
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public String retrieveFields = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Object Type",
      description = "The Salesforce object type to retrieve",
      defaultValue = "",
      dependsOn = "lookupMode",
      triggeredByValue = {"RETRIEVE"},
      displayPosition = 85,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public String sObjectType = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Field Mappings",
      defaultValue = "",
      description = "Mappings from Salesforce field names to SDC field names",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   @ListBeanModel
   public List fieldMappings;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values",
      defaultValue = "FIRST_ONLY",
      displayPosition = 95,
      displayMode = DisplayMode.ADVANCED,
      group = "QUERY"
   )
   @ValueChooserModel(MultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Missing Values Behavior",
      description = "How to handle missing values when no default value is defined.",
      defaultValue = "PASS_RECORD_ON",
      displayPosition = 97,
      displayMode = DisplayMode.ADVANCED,
      group = "QUERY"
   )
   @ValueChooserModel(MissingValuesBehaviorChooserValues.class)
   public MissingValuesBehavior missingValuesBehavior;
   @ConfigDefBean(
      groups = {"QUERY"}
   )
   public CacheConfig cacheConfig;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Include Deleted Records",
      description = "When enabled, the processor will additionally retrieve deleted records from the Recycle Bin",
      defaultValue = "false",
      displayPosition = 82,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public boolean queryAll;

   public ForceLookupConfigBean() {
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
      this.missingValuesBehavior = MissingValuesBehavior.DEFAULT;
      this.cacheConfig = new CacheConfig();
      this.queryAll = false;
      this.queryExistingData = true;
   }
}
