package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.googlecloud.BigQueryCredentialsConfig;
import com.streamsets.pipeline.stage.bigquery.enterprise.configuration.BigQueryProxyConfig;
import java.util.List;

public class BigQueryExecutorConfig {
   @ConfigDefBean(
      groups = {"BIGQUERY_CONNECTION"}
   )
   public BigQueryCredentialsConfig credentials = new BigQueryCredentialsConfig();
   @ConfigDefBean(
      groups = {"BIGQUERY_CONNECTION"}
   )
   public BigQueryProxyConfig proxyConfig = new BigQueryProxyConfig();
   @ConfigDef(
      required = true,
      label = "Connection Pool Size",
      description = "When set to 0, uses one connection for single-threaded pipelines. For multithreaded pipelines, 0 allows matching the number of threads specified in the origin.",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 0L,
      max = 100L,
      displayPosition = 120,
      group = "BIGQUERY_CONNECTION"
   )
   public int connectionPoolSize = 1;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Legacy SQL",
      description = "Enables using legacy SQL. Otherwise, the destination expects queries in standard SQL.",
      defaultValue = "false",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "BIGQUERY_CONNECTION"
   )
   public boolean useLegacySql = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Cached Query Results",
      description = "Uses the results stored in the Google Cloud Storage query cache. Use with caution.",
      defaultValue = "true",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "BIGQUERY_CONNECTION"
   )
   public boolean useQueryCache = true;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.LIST,
      mode = Mode.SQL,
      label = "SQL Queries",
      description = "SQL queries to execute for each event record.",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      displayPosition = 10,
      defaultValue = "",
      group = "QUERIES"
   )
   public List queries;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Query Submission",
      description = "Determines whether the destination submits one query at a time, waiting for each query to complete before submitting the next one, or if it submits all queries at once.",
      displayPosition = 20,
      group = "QUERIES",
      defaultValue = "SEQUENTIAL"
   )
   @ValueChooserModel(QueryModeChooserValues.class)
   public QueryMode queryMode;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.BOOLEAN,
      label = "Query Result Count in Events",
      description = "Includes the number of rows impacted by a query in generated event records.",
      defaultValue = "false",
      displayPosition = 30,
      group = "QUERIES"
   )
   public boolean queryResultCount;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "${5 * MINUTES}",
      label = "Query Timeout (sec)",
      elDefs = {TimeEL.class},
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "QUERIES",
      min = 1L
   )
   public long timeout;

   public BigQueryExecutorConfig() {
      this.queryMode = QueryMode.SEQUENTIAL;
      this.queryResultCount = false;
      this.timeout = 300L;
   }
}
