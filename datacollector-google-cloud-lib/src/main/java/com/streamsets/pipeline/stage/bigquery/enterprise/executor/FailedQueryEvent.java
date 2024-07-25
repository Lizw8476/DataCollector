package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "failed-query",
   version = 1,
   description = "Generated when a query fails to execute."
)
public class FailedQueryEvent {
   public static final String FAILED_QUERY_EVENT = "failed-query";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "query",
      description = "The query that failed"
   )
   public static final String QUERY_EVENT_FIELD = "query";
   public static final EventCreator eventCreator = (new EventCreator.Builder("failed-query", 1)).withRequiredField("query").build();

   private FailedQueryEvent() {
      throw new IllegalStateException("Instantiation of this class is not allowed");
   }
}
