package com.streamsets.pipeline.stage.webclient.common.model;

public enum RetryAnswer {
   Unnecessary(false),
   Exhausted(false),
   Necessary(true);

   public final boolean retry;

   private RetryAnswer(boolean retry) {
      this.retry = retry;
   }

   // $FF: synthetic method
   private static RetryAnswer[] $values() {
      return new RetryAnswer[]{Unnecessary, Exhausted, Necessary};
   }
}
