package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "table-finished",
   description = "Generated when the origin completes processing all data within a table.",
   version = 1
)
public class TableFinishedEvent {
   public static final String TABLE_FINISHED_TAG = "table-finished";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "schema",
      description = "The schema associated with the table."
   )
   public static final String SCHEMA_FIELD = "schema";
   @EventFieldDef(
      name = "table",
      description = "The table that has been processed."
   )
   public static final String TABLE_FIELD = "table";
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("table-finished", 1)).withRequiredField("schema").withRequiredField("table").build();

   public static synchronized void createTableFinishedEvent(PushSource.Context context, BatchContext batchContext, TableRuntimeContext tableRuntimeContext) {
      EVENT_CREATOR.create(context, batchContext).with("schema", tableRuntimeContext.getSourceTableContext().getSchema()).with("table", tableRuntimeContext.getSourceTableContext().getTableName()).createAndSend();
   }
}
