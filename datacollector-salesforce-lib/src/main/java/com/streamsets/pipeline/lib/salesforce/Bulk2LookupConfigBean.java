package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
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

public class Bulk2LookupConfigBean extends Bulk2InputConfigBean {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "SOQL Query",
      description = "SELECT <field>, ... FROM <object name> WHERE <field> <operator> <expression>",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public String soqlQuery;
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

   public Bulk2LookupConfigBean() {
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
      this.missingValuesBehavior = MissingValuesBehavior.DEFAULT;
      this.cacheConfig = new CacheConfig();
   }
}
