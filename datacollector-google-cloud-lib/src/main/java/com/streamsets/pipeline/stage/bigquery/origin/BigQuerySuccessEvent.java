package com.streamsets.pipeline.stage.bigquery.origin;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "big-query-success",
   description = "Generated when the origin successfully completes a query.",
   version = 1
)
public class BigQuerySuccessEvent {
   public static final String BIG_QUERY_SUCCESS_TAG = "big-query-success";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "query",
      description = "Query that completed successfully.",
      optional = true
   )
   public static final String QUERY = "query";
   @EventFieldDef(
      name = "timestamp",
      description = "Timestamp when the query completed.",
      optional = true
   )
   public static final String TIMESTAMP = "timestamp";
   @EventFieldDef(
      name = "rows",
      description = "Number of processed rows.",
      optional = true
   )
   public static final String ROW_COUNT = "rows";
   @EventFieldDef(
      name = "offset",
      description = "Offset after the query completed.",
      optional = true
   )
   public static final String SOURCE_OFFSET = "offset";
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("big-query-success", 1)).withRequiredField("query").withRequiredField("timestamp").withRequiredField("rows").withRequiredField("offset").build();
}
