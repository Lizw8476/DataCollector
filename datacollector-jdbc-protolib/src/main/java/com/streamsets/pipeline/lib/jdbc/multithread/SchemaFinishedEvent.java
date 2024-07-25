package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.event.EventCreator;
import java.util.List;

@EventDef(
   type = "schema-finished",
   description = "Generated when the origin completes processing all data within a schema.",
   version = 1
)
public class SchemaFinishedEvent {
   public static final String SCHEMA_FINISHED_TAG = "schema-finished";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "schema",
      description = "The schema that has been fully processed."
   )
   public static final String SCHEMA_FIELD = "schema";
   @EventFieldDef(
      name = "tables",
      description = "A list of the tables in the schema that have been fully processed."
   )
   public static final String TABLES_FIELD = "tables";
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("schema-finished", 1)).withRequiredField("schema").withRequiredField("tables").build();

   public static void createSchemaFinishedEvent(PushSource.Context context, BatchContext batchContext, TableRuntimeContext tableRuntimeContext, List allTables) {
      EVENT_CREATOR.create(context, batchContext).with("schema", tableRuntimeContext.getSourceTableContext().getSchema()).withStringList("tables", allTables).createAndSend();
   }
}
