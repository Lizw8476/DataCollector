package com.streamsets.pipeline.stage.webclient.common.condition.event;

public enum WebClientEventType {
   HTTP_REQUEST("http_request"),
   NO_MORE_DATA("no-more-data");

   private final String label;

   private WebClientEventType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WebClientEventType[] $values() {
      return new WebClientEventType[]{HTTP_REQUEST, NO_MORE_DATA};
   }
}
