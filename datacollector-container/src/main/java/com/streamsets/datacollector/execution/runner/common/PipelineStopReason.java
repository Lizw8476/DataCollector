package com.streamsets.datacollector.execution.runner.common;

public enum PipelineStopReason {
   UNKNOWN,
   UNUSED,
   USER_ACTION,
   FAILURE,
   FINISHED;

   // $FF: synthetic method
   private static PipelineStopReason[] $values() {
      return new PipelineStopReason[]{UNKNOWN, UNUSED, USER_ACTION, FAILURE, FINISHED};
   }
}
