package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;

@EventDef(
   type = "START",
   description = "Generated when the origin starts processing a new file.",
   version = 1
)
public class StartEvent {
   public static final String START_TAG = "START";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "fileName",
      description = "Name of the file that the origin started processing."
   )
   public static final String FILE_NAME = "fileName";
}
