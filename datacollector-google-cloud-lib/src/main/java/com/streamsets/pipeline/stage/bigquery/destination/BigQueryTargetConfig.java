package com.streamsets.pipeline.stage.bigquery.destination;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.googlecloud.BigQueryCredentialsConfig;

public class BigQueryTargetConfig {
   @ConfigDef(
      required = true,
      label = "Dataset",
      type = Type.STRING,
      defaultValue = "${record:attribute('dataset')}",
      description = "Dataset name or an expression to obtain the dataset name from the record",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "BIGQUERY",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String datasetEL;
   @ConfigDef(
      required = true,
      label = "Table Name",
      type = Type.STRING,
      defaultValue = "${record:attribute('table')}",
      description = "Table name or an expression to obtain the table name from the record",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "BIGQUERY",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String tableNameEL;
   @ConfigDef(
      required = false,
      label = "Insert Id Expression",
      type = Type.STRING,
      description = "Expression for the insertId to insert or update. Leave blank to perform an insert for each record",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "BIGQUERY",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String rowIdExpression;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Invalid Column",
      description = "If enabled, field paths that cannot be mapped to columns will be ignored",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "BIGQUERY"
   )
   public boolean ignoreInvalidColumn;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Table Cache size",
      description = "Configures the cache size for storing TableId entries. Use -1 for unlimited number of tableId entries in the cache.",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "BIGQUERY",
      min = -1L,
      max = 2147483647L
   )
   public int maxCacheSize = -1;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public BigQueryCredentialsConfig credentials = new BigQueryCredentialsConfig();
}
