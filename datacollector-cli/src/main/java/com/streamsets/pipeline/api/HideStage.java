package com.streamsets.pipeline.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.TYPE})
public @interface HideStage {
   Type[] value();

   public static enum Type {
      FIELD_PROCESSOR,
      ERROR_STAGE,
      LIFECYCLE_STAGE,
      STATS_AGGREGATOR_STAGE,
      CONNECTION_VERIFIER;

      // $FF: synthetic method
      private static Type[] $values() {
         return new Type[]{FIELD_PROCESSOR, ERROR_STAGE, LIFECYCLE_STAGE, STATS_AGGREGATOR_STAGE, CONNECTION_VERIFIER};
      }
   }
}
