package com.streamsets.pipeline.stage.processor.controlHub;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HttpMethod implements Label {
   GET("GET"),
   PUT("PUT"),
   POST("POST"),
   DELETE("DELETE"),
   EXPRESSION("Expression");

   private final String label;

   private HttpMethod(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HttpMethod[] $values() {
      return new HttpMethod[]{GET, PUT, POST, DELETE, EXPRESSION};
   }
}
