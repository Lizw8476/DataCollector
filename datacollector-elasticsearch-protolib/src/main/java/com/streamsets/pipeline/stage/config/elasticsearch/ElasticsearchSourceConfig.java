package com.streamsets.pipeline.stage.config.elasticsearch;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.OffsetEL;
import com.streamsets.pipeline.lib.el.TimeEL;

public class ElasticsearchSourceConfig extends ElasticsearchConfig {
   private static final String QUERY_CONFIG_NAME = "query";
   public static final String QUERY_CONFIG_PATH = "query";
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Index",
      description = "Optional index to scope query",
      group = "ELASTIC_SEARCH",
      displayMode = DisplayMode.BASIC,
      displayPosition = 50
   )
   public String index;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Mapping",
      description = "Optional type mapping to scope query",
      group = "ELASTIC_SEARCH",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC
   )
   public String mapping;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Incremental Mode",
      description = "Fetches data incrementally based on the offset field until the pipeline is stopped",
      defaultValue = "false",
      group = "ELASTIC_SEARCH",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC
   )
   public boolean isIncrementalMode = false;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Query Interval",
      description = "Interval at which to run the provided incremental query",
      defaultValue = "${1 * HOURS}",
      elDefs = {TimeEL.class},
      dependsOn = "isIncrementalMode",
      triggeredByValue = {"true"},
      group = "ELASTIC_SEARCH",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC
   )
   public long queryInterval = 3600L;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Offset Field",
      description = "Field name to use for tracking offset in the result.",
      defaultValue = "timestamp",
      dependsOn = "isIncrementalMode",
      triggeredByValue = {"true"},
      group = "ELASTIC_SEARCH",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC
   )
   public String offsetField = "timestamp";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Initial Offset",
      description = "Initial value to use when Reset Origin is performed.",
      defaultValue = "now-1d/d",
      dependsOn = "isIncrementalMode",
      triggeredByValue = {"true"},
      group = "ELASTIC_SEARCH",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC
   )
   public String initialOffset = "now-1d/d";
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.JSON,
      label = "Query",
      defaultValue = "{\n  \"query\": {\n    \"match_all\": {}\n  }\n}",
      description = "Elasticsearch query to run",
      elDefs = {OffsetEL.class},
      group = "ELASTIC_SEARCH",
      displayPosition = 130,
      displayMode = DisplayMode.BASIC
   )
   public String query = "{\n  \"query\": {\n    \"match_all\": {}\n  }\n}";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Scroll Timeout",
      description = "Maximum amount of time to keep the search context alive",
      defaultValue = "1m",
      group = "ELASTIC_SEARCH",
      displayPosition = 140,
      displayMode = DisplayMode.ADVANCED
   )
   public String cursorTimeout = "1m";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Delete Scroll on Pipeline Stop",
      description = "Whether to explicitly delete the scroll on pipeline stop, or let it expire",
      defaultValue = "true",
      group = "ELASTIC_SEARCH",
      displayPosition = 150,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean deleteCursor = true;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Batch Size",
      description = "Maximum results to fetch per request from Elasticsearch",
      defaultValue = "1000",
      group = "ELASTIC_SEARCH",
      displayPosition = 160,
      displayMode = DisplayMode.ADVANCED
   )
   public int maxBatchSize = 1000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Slices",
      description = "Number of slices per scroll to process in parallel",
      min = 1L,
      max = 200L,
      group = "ELASTIC_SEARCH",
      displayPosition = 170,
      displayMode = DisplayMode.ADVANCED
   )
   public int numSlices = 1;
}
