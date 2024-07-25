package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;

@EventDef(
   type = "END",
   description = "Generated when the origin finishes processing a file.",
   version = 1
)
public class EndEvent {
   public static final String END_TAG = "END";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "fileName",
      description = "Name of the file that the origin finished processing."
   )
   public static final String FILE_NAME = "fileName";
}
