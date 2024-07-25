package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "successful-query",
   version = 1,
   description = "Generated when a query executes successfully."
)
public class SuccessfulQueryEvent {
   public static final String SUCCESSFUL_QUERY_EVENT = "successful-query";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "query",
      description = "The query that succeeded"
   )
   public static final String QUERY_EVENT_FIELD = "query";
   @EventFieldDef(
      name = "query-result",
      description = "The number of affected rows. Included when the 'Query Result Count in Events' option is set",
      optional = true
   )
   public static final String QUERY_RESULT_FIELD = "query-result";
   public static final EventCreator eventCreator = (new EventCreator.Builder("successful-query", 1)).withRequiredField("query").withOptionalField("query-result").build();

   private SuccessfulQueryEvent() {
      throw new IllegalStateException("Instantiation of this class is not allowed");
   }
}
