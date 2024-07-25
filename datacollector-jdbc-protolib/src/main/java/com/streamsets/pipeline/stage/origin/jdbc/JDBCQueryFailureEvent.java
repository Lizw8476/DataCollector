package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "jdbc-query-failure",
   description = "Generated when origin completes processing the data returned from a query.",
   version = 1
)
public class JDBCQueryFailureEvent {
   public static final String QUERY_FAILURE_TAG = "jdbc-query-failure";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "query",
      description = "Query that completed successfully."
   )
   public static final String QUERY = "query";
   @EventFieldDef(
      name = "timestamp",
      description = "Timestamp when the query completed."
   )
   public static final String TIMESTAMP = "timestamp";
   @EventFieldDef(
      name = "rows",
      description = "Number of processed rows."
   )
   public static final String ROW_COUNT = "rows";
   @EventFieldDef(
      name = "offset",
      description = "Offset after the query completed."
   )
   public static final String SOURCE_OFFSET = "offset";
   @EventFieldDef(
      name = "error",
      description = "First error message.",
      optional = true
   )
   public static final String ERROR = "error";
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("jdbc-query-failure", 1)).withRequiredField("query").withRequiredField("timestamp").withRequiredField("rows").withRequiredField("offset").withOptionalField("error").build();
}
