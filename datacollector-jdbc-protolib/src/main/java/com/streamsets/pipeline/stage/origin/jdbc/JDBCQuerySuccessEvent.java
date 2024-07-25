package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "jdbc-query-success",
   description = "Generated when origin completes processing the data returned from a query.",
   version = 1
)
public class JDBCQuerySuccessEvent {
   public static final String QUERY_SUCCESS_TAG = "jdbc-query-success";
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
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("jdbc-query-success", 1)).withRequiredField("query").withRequiredField("timestamp").withRequiredField("rows").withRequiredField("offset").build();
}
