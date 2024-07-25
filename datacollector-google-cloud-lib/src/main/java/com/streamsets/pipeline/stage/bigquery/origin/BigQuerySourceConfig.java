package com.streamsets.pipeline.stage.bigquery.origin;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.googlecloud.BigQueryCredentialsConfig;

public class BigQuerySourceConfig {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "Query",
      displayMode = DisplayMode.BASIC,
      displayPosition = 10,
      group = "BIGQUERY"
   )
   public String query = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Legacy SQL",
      description = "By default, standard SQL is used. When checked, legacy SQL is used.",
      defaultValue = "false",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "BIGQUERY"
   )
   public boolean useLegacySql = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use cached query results",
      defaultValue = "true",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "BIGQUERY"
   )
   public boolean useQueryCache = true;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "${5 * MINUTES}",
      label = "Query Timeout (sec)",
      elDefs = {TimeEL.class},
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "BIGQUERY",
      min = 1L
   )
   public long timeout = 300L;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (records)",
      description = "Max number of records per batch",
      displayPosition = 1000,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize = 1000;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public BigQueryCredentialsConfig credentials = new BigQueryCredentialsConfig();
}
