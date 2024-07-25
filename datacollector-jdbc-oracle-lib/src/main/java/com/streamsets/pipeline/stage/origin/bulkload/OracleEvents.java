package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.lib.event.EventCreator;

public class OracleEvents {
   private static final String TABLE_FINISHED_TAG = "table-finished";
   static final String TABLE_FIELD = "table";
   static final String SCHEMA_FIELD = "schema";
   static final String RECORD_COUNT = "record-count";
   static final EventCreator TABLE_FINISHED = (new EventCreator.Builder("table-finished", 1)).withRequiredField("schema").withRequiredField("table").withRequiredField("record-count").build();
}
