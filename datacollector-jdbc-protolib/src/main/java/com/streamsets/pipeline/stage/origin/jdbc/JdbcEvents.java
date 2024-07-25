package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class JdbcEvents {
   public static final String SCHEMA_CHANGE_TAG = "schema-change";
   public static EventCreator SCHEMA_CHANGE = (new EventCreator.Builder("schema-change", 1)).withRequiredField("source-table-schema-name").withRequiredField("source-table-name").withRequiredField("capture-instance-name").build();

   private JdbcEvents() {
   }
}
