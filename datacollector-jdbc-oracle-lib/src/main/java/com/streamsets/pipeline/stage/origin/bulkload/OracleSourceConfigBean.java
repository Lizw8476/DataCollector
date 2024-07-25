package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.List;

public class OracleSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Tables",
      description = "Information about the tables to read",
      displayPosition = 20,
      group = "JDBC"
   )
   @ListBeanModel
   public List tablesWithSchema = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "50",
      label = "Batches per Request",
      description = "Number of batches to fetch from the database in each request",
      displayPosition = 15,
      group = "ADVANCED",
      min = 1L
   )
   public int batchesPerRequest;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size",
      description = "Maximum number of records per batch",
      displayPosition = 20,
      group = "ADVANCED",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Minimum Task Size",
      description = " A task with less than the minimum is merged with other tasks to reach the minimum. Use -1 for no minimum",
      displayPosition = 25,
      min = -1L,
      max = 2147483647L,
      group = "ADVANCED"
   )
   public int minimumTaskSize;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Stop for SQL Exception",
      description = "Stops the pipeline when a SQLException occurs while consuming records",
      displayPosition = 30,
      defaultValue = "false",
      group = "ADVANCED"
   )
   public boolean stopThePipelineOnError;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Case Sensitive",
      description = "Execute all the queries taking into account the case of the schemas and tables",
      displayPosition = 40,
      defaultValue = "false",
      group = "ADVANCED"
   )
   public boolean isCaseSensitive;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Isolation Levels",
      description = "Does the whole load within a transaction ",
      displayPosition = 50,
      defaultValue = "false",
      group = "ADVANCED"
   )
   public boolean applyIsolationLevel;
}
