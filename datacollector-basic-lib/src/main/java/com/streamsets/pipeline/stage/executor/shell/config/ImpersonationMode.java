package com.streamsets.pipeline.stage.executor.shell.config;

public enum ImpersonationMode {
   CURRENT_USER,
   DISABLED;

   // $FF: synthetic method
   private static ImpersonationMode[] $values() {
      return new ImpersonationMode[]{CURRENT_USER, DISABLED};
   }
}
