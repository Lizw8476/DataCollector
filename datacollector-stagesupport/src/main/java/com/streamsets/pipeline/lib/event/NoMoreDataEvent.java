package com.streamsets.pipeline.lib.event;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;

@EventDef(
   type = "no-more-data",
   description = "Generated after the origin processes all data.",
   version = 2
)
public class NoMoreDataEvent {
   public static final String NO_MORE_DATA_TAG = "no-more-data";
   public static final int VERSION = 2;
   @EventFieldDef(
      name = "record-count",
      description = "Number of records successfully processed since the pipeline started or since the last no-more-data event was generated.",
      optional = true
   )
   public static final String RECORD_COUNT = "record-count";
   @EventFieldDef(
      name = "error-count",
      description = "Number of error records generated since the pipeline started or since the last no-more-data event was created.",
      optional = true
   )
   public static final String ERROR_COUNT = "error-count";
   @EventFieldDef(
      name = "file-count",
      description = "Number of objects that the origin successfully processed and attempted to process. Includes objects that could not be processed or fully processed, as well as successfully processed objects.",
      optional = true
   )
   public static final String FILE_COUNT = "file-count";
   public static EventCreator EVENT_CREATOR = (new EventCreator.Builder("no-more-data", 2)).withOptionalField("record-count").withOptionalField("error-count").withOptionalField("file-count").build();
}
