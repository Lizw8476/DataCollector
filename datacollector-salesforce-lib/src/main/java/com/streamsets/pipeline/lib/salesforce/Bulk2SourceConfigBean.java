package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.OffsetEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;

public class Bulk2SourceConfigBean extends Bulk2InputConfigBean {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "SOQL Query",
      description = "SELECT <offset field>, <more fields>, ... FROM <object name> WHERE <offset field> > ${OFFSET} ORDER BY <offset field>",
      elDefs = {OffsetEL.class},
      evaluation = Evaluation.IMPLICIT,
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public String soqlQuery;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Number of Threads",
      description = "Number of processor threads for each job. It should be based on the CPU cores expected to be dedicated to the pipeline. Note that batches may be processed out of order when using multiple threads.",
      defaultValue = "1",
      min = 1L,
      group = "QUERY",
      displayPosition = 82,
      displayMode = DisplayMode.ADVANCED
   )
   public int numThreads;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Incremental Mode",
      description = "Incremental Mode will substitute the most recent value of <offsetColumn> in place of ${OFFSET} so that only 'new' records are read. Non-incremental (full) mode will instead substitute the Initial Offset so that the same query is repeated.",
      displayPosition = 85,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public boolean incrementalMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "${1 * MINUTES}",
      label = "Query Interval",
      displayPosition = 87,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "QUERY"
   )
   public long queryInterval;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "000000000000000",
      label = "Initial Offset",
      description = "Initial value to insert for ${offset}. Subsequent queries will use the result of the Next Offset Query",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "QUERY"
   )
   public String initialOffset;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "Id",
      label = "Offset Field",
      description = "Field checked to track current offset.",
      displayPosition = 95,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   public String offsetColumn;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Disable Query Validation",
      description = "Disables validation of query formatting such as presence of ${OFFSET} or ORDER BY clause.",
      defaultValue = "false",
      displayPosition = 300,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean disableValidation = false;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "",
      label = "Maximum Records per Query Result Set",
      description = "The maximum number of records to retrieve per set of results for the query. If you are working with a very large number of query results, you may experience a timeout before receiving all the data from Salesforce. To prevent a timeout, specify the maximum number of records per result set in the maxRecords parameter. This splits the results into smaller sets with this value as  the maximum size. If you don’t provide a value for this parameter, Salesforce uses a default value based on the service.",
      displayPosition = 310,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int maxRecords;
   @ConfigDefBean(
      groups = {"FORCE", "QUERY", "SUBSCRIBE", "ADVANCED"}
   )
   public BasicConfig basicConfig = new BasicConfig();
}
