package com.streamsets.pipeline.stage.origin.jdbc.cdc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import java.util.List;

public class CDCSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Batch Size (records)",
      description = "Maximum number of records in a batch",
      displayPosition = 30,
      defaultValue = "100",
      group = "JDBC",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Tables",
      description = "Tables to track",
      group = "CDC"
   )
   @ListBeanModel
   public List schemaTableConfigs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "[\"INSERT\", \"UPDATE\", \"DELETE\"]",
      label = "Operations",
      description = "Operations to capture as records. All other operations are ignored.",
      displayPosition = 70,
      group = "CDC"
   )
   @MultiValueChooserModel(ChangeTypesChooserValues.class)
   public List changeTypes;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Case Sensitive Names",
      description = "Use for lower or mixed-case database, table and field names. By default, names are changed to all caps. Select only when the database or tables were created with quotation marks around the names.",
      displayPosition = 30,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean caseSensitive;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Log Miner Query Timeout (seconds)",
      description = "Maximum time to wait for the log miner query to finish. Zero means no limit",
      displayPosition = 1000,
      min = 0L,
      max = 2147483647L,
      defaultValue = "1800",
      group = "JDBC",
      elDefs = {TimeEL.class}
   )
   public int queryTimeout;
}
