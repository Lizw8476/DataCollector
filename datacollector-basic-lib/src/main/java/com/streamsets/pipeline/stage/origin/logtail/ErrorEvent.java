package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;

@EventDef(
   type = "ERROR",
   description = "Generated when the origin fails to process the file.",
   version = 1
)
public class ErrorEvent {
   public static final String ERROR_TAG = "ERROR";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "fileName",
      description = "Name of the file that the origin failed to process."
   )
   public static final String FILE_NAME = "fileName";
}
