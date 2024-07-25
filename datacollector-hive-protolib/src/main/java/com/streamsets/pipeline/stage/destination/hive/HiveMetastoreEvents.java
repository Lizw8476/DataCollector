package com.streamsets.pipeline.stage.destination.hive;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class HiveMetastoreEvents {
   public static EventCreator NEW_TABLE = (new EventCreator.Builder("new-table", 2)).withRequiredField("table").withRequiredField("columns").withRequiredField("partitions").build();
   public static EventCreator NEW_COLUMNS = (new EventCreator.Builder("new-columns", 1)).withRequiredField("table").withRequiredField("columns").build();
   public static EventCreator NEW_PARTITION = (new EventCreator.Builder("new-partition", 1)).withRequiredField("table").withRequiredField("partition").build();
   public static EventCreator AVRO_SCHEMA_STORED = (new EventCreator.Builder("avro-schema-stored", 1)).withRequiredField("table").withRequiredField("avro_schema").withRequiredField("schema_location").build();

   private HiveMetastoreEvents() {
   }
}
