package com.streamsets.pipeline.api;

public enum StageBehaviorFlags {
   PURE_FUNCTION,
   PASSTHROUGH,
   USER_CODE_INJECTION;

   // $FF: synthetic method
   private static StageBehaviorFlags[] $values() {
      return new StageBehaviorFlags[]{PURE_FUNCTION, PASSTHROUGH, USER_CODE_INJECTION};
   }
}
