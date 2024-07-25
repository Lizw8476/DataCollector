package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElConstant;

public class OffsetEL {
   @ElConstant(
      name = "OFFSET",
      description = ""
   )
   public static final String OFFSET = "${offset}";

   private OffsetEL() {
   }
}
