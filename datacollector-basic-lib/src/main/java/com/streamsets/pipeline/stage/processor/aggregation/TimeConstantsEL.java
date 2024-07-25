package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.ElConstant;

public class TimeConstantsEL {
   @ElConstant(
      name = "SECOND",
      description = ""
   )
   public static final int SECOND = 1;
   @ElConstant(
      name = "MINUTE",
      description = ""
   )
   public static final int MINUTE = 60;
   @ElConstant(
      name = "HOUR",
      description = ""
   )
   public static final int HOUR = 216000;
   @ElConstant(
      name = "DAY",
      description = ""
   )
   public static final int DAY = 5184000;

   private TimeConstantsEL() {
   }
}
