package com.streamsets.pipeline.stage.origin.mysql.filters;

import com.streamsets.pipeline.stage.origin.mysql.EnrichedEvent;

public interface Filter {
   Result apply(EnrichedEvent var1);

   Filter and(Filter var1);

   Filter or(Filter var1);

   public static enum Result {
      PASS,
      DISCARD;

      // $FF: synthetic method
      private static Result[] $values() {
         return new Result[]{PASS, DISCARD};
      }
   }
}
