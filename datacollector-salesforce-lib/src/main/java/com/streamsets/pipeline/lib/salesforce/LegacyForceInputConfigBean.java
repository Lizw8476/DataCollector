package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class LegacyForceInputConfigBean extends ForceInputConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Query Existing Data",
      description = "If enabled, existing data will be read from Force.com.",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "FORCE"
   )
   public boolean queryExistingData;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Include Deleted Records",
      description = "When enabled, the processor will additionally retrieve deleted records from the Recycle Bin",
      defaultValue = "false",
      displayPosition = 82,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "queryExistingData",
   triggeredByValues = {"true"}
)},
      group = "QUERY"
   )
   public boolean queryAll = false;
   @ConfigDefBean(
      groups = {"QUERY"}
   )
   public ForceBulkConfigBean bulkConfig = new ForceBulkConfigBean();
}
