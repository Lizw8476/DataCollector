package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class Bulk2InputConfigBean extends ForceInputConfigBean {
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
   public boolean queryAll = false;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Poll Interval",
      description = "Interval for polling Bulk API 2.0 for Job status, in milliseconds.",
      defaultValue = "2000",
      min = 0L,
      group = "QUERY",
      displayPosition = 98,
      displayMode = DisplayMode.ADVANCED
   )
   public int pollInterval;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      label = "Maximum Query Columns",
      description = "Maximum number of columns that the query can retrieve. If the queried object has more columns, the query will fail.",
      defaultValue = "512",
      group = "QUERY",
      displayPosition = 95,
      displayMode = DisplayMode.ADVANCED
   )
   public int maxColumns;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      label = "Salesforce Query Timeout",
      description = "Maximum number of seconds to wait for a response from Salesforce.",
      defaultValue = "60",
      group = "QUERY",
      displayPosition = 96,
      displayMode = DisplayMode.ADVANCED
   )
   public int queryTimeout;
}
