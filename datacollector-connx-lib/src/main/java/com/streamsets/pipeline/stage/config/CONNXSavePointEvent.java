package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "connx-savepoint-success",
   description = "Generated when origin completes processing the DataSync Savepoint call.",
   version = 1
)
public class CONNXSavePointEvent {
   public static final String QUERY_SUCCESS_TAG = "connx-savepoint-success";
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
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("connx-savepoint-success", 1)).withRequiredField("query").withRequiredField("timestamp").build();
}
