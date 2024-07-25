package com.streamsets.pipeline.stage.webclient.common.model;

public enum ReactionHandling {
   Default,
   Record,
   Error,
   Abort;

   // $FF: synthetic method
   private static ReactionHandling[] $values() {
      return new ReactionHandling[]{Default, Record, Error, Abort};
   }
}
