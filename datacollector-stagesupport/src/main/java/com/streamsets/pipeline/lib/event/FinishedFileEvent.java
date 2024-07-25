package com.streamsets.pipeline.lib.event;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;

@EventDef(
   type = "finished-file",
   description = "Generated when the origin finishes processing a file.",
   version = 2
)
public class FinishedFileEvent {
   public static final String FINISHED_FILE_TAG = "finished-file";
   public static final int VERSION = 2;
   @EventFieldDef(
      name = "filepath",
      description = "Path and name of the file that the origin finished processing."
   )
   public static final String FILE_PATH = "filepath";
   @EventFieldDef(
      name = "record-count",
      description = "Number of records successfully generated from the file.",
      optional = true
   )
   public static final String RECORD_COUNT = "record-count";
   @EventFieldDef(
      name = "error-count",
      description = "Number of error records generated from the file.",
      optional = true
   )
   public static final String ERROR_COUNT = "error-count";
   public static EventCreator EVENT_CREATOR = (new EventCreator.Builder("finished-file", 2)).withRequiredField("filepath").withOptionalField("record-count").withOptionalField("error-count").build();
}
