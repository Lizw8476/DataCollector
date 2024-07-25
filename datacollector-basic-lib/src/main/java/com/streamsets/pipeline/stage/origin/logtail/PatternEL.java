package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.ElConstant;

public class PatternEL {
   private static final String TOKEN_NAME = "PATTERN";
   public static final String TOKEN = "${PATTERN}";
   @ElConstant(
      name = "PATTERN",
      description = ""
   )
   public static final String PATTERN = "${PATTERN}";

   private PatternEL() {
   }
}
