package com.streamsets.pipeline.lib.event;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;

@EventDef(
   type = "new-file",
   description = "Generated when the origin starts processing a new file.",
   version = 1
)
public class NewFileEvent {
   public static final String NEW_FILE_TAG = "new-file";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "filepath",
      description = "Path and name of the file that the origin started processing."
   )
   public static final String FILE_PATH = "filepath";
   public static EventCreator EVENT_CREATOR = (new EventCreator.Builder("new-file", 1)).withRequiredField("filepath").build();
}
