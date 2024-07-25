package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "connx-finalize-success",
   description = "Generated when origin completes processing the DataSync Finalize call.",
   version = 1
)
public class CONNXFinalizeEvent {
   public static final String QUERY_SUCCESS_TAG = "connx-finalize-success";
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
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("connx-finalize-success", 1)).withRequiredField("query").withRequiredField("timestamp").build();
}
