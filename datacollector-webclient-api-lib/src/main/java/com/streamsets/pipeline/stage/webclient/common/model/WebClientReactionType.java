package com.streamsets.pipeline.stage.webclient.common.model;

public enum WebClientReactionType {
   Success("Success"),
   Failure("Failure"),
   Error("Error"),
   Timeout("Timeout"),
   Exception("Exception"),
   Shutdown("Shutdown");

   private final String label;

   private WebClientReactionType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WebClientReactionType[] $values() {
      return new WebClientReactionType[]{Success, Failure, Error, Timeout, Exception, Shutdown};
   }
}
