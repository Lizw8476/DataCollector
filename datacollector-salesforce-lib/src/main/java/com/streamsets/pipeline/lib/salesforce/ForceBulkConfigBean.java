package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class ForceBulkConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use PK Chunking",
      description = "Enables automatic primary key (PK) chunking for the bulk query job. Note that the 'Query All' option and offsets are not used with PK Chunking, and the SOQL Query cannot contain an ORDER BY clause, or contain the Id field in a WHERE clause.",
      displayPosition = 74,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "useBulkAPI^",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public boolean usePKChunking;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "100000",
      min = 1L,
      max = 250000L,
      label = "Chunk Size",
      displayPosition = 76,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "usePKChunking",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public int chunkSize;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Start Id",
      description = "Optional 15- or 18-character record ID to be used as the lower boundary for the first chunk. If omitted, all records matching the query will be retrieved.",
      displayPosition = 78,
      displayMode = DisplayMode.BASIC,
      dependsOn = "usePKChunking",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String startId;
}
