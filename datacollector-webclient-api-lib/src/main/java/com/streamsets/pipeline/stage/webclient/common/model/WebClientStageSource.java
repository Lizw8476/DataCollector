package com.streamsets.pipeline.stage.webclient.common.model;

public enum WebClientStageSource {
   Origin("wco"),
   Processor("wcp"),
   Destination("wcd");

   private final String source;

   private WebClientStageSource(String source) {
      this.source = source;
   }

   public String source() {
      return this.source;
   }

   // $FF: synthetic method
   private static WebClientStageSource[] $values() {
      return new WebClientStageSource[]{Origin, Processor, Destination};
   }
}
