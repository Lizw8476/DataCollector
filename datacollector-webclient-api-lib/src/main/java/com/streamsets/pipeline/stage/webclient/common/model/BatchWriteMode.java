package com.streamsets.pipeline.stage.webclient.common.model;

public enum BatchWriteMode {
   Immediate(WebClientPhase.Task),
   Delayed(WebClientPhase.Plan),
   Deferred(WebClientPhase.Work);

   private final WebClientPhase phase;

   private BatchWriteMode(WebClientPhase phase) {
      this.phase = phase;
   }

   public WebClientPhase getPhase() {
      return this.phase;
   }

   // $FF: synthetic method
   private static BatchWriteMode[] $values() {
      return new BatchWriteMode[]{Immediate, Delayed, Deferred};
   }
}
