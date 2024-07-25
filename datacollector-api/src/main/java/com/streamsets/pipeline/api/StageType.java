package com.streamsets.pipeline.api;

public enum StageType {
   SOURCE,
   PROCESSOR,
   TARGET,
   EXECUTOR,
   PIPELINE;

   public boolean isOneOf(StageType... types) {
      if (types == null) {
         return false;
      } else {
         StageType[] var2 = types;
         int var3 = types.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            StageType t = var2[var4];
            if (this == t) {
               return true;
            }
         }

         return false;
      }
   }

   // $FF: synthetic method
   private static StageType[] $values() {
      return new StageType[]{SOURCE, PROCESSOR, TARGET, EXECUTOR, PIPELINE};
   }
}
