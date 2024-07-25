package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "connx-update-success",
   description = "Generated when origin completes processing the query for DataSync CDC Updates.",
   version = 1
)
public class CONNXCDCUpdateEvent {
   public static final String QUERY_SUCCESS_TAG = "connx-update-success";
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
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("connx-update-success", 1)).withRequiredField("query").withRequiredField("timestamp").withRequiredField("rows").build();
}
