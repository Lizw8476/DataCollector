package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.events;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "offset-removed",
   description = "Generated when the origin fails to process the file.",
   version = 1
)
public class OffsetRemovedEvent {
   public static final String OFFSET_REMOVED_TAG = "offset-removed";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "offset",
      description = "The actual offset that has been removed."
   )
   public static final String OFFSET = "offset";
   @EventFieldDef(
      name = "offset-table-name",
      description = "CDC table name from which the offset has been removed."
   )
   public static final String OFFSET_TABLE_NAME = "offset-table-name";
   @EventFieldDef(
      name = "offset-start-lsn",
      description = "Start LSN value stored in the offset."
   )
   public static final String OFFSET_START_LSN = "offset-start-lsn";
   @EventFieldDef(
      name = "num-rows-in-table-before-offset-removed",
      description = "Number of rows present in the table before the offset was removed.",
      optional = true
   )
   public static final String NUM_ROWS_IN_TABLE_BEFORE_OFFSET_REMOVED = "num-rows-in-table-before-offset-removed";
   @EventFieldDef(
      name = "offset-min-lsn",
      description = "Minimum LSN value present in the table before the offset was removed.",
      optional = true
   )
   public static final String OFFSET_MIN_LSN = "offset-min-lsn";
   public static EventCreator EVENT_CREATOR = (new EventCreator.Builder("offset-removed", 1)).withRequiredField("offset").withRequiredField("offset-table-name").withRequiredField("offset-start-lsn").withOptionalField("num-rows-in-table-before-offset-removed").withOptionalField("offset-min-lsn").build();
}
