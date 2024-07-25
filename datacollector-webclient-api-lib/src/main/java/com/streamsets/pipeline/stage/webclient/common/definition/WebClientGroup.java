package com.streamsets.pipeline.stage.webclient.common.definition;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum WebClientGroup implements Label {
   Connection("Connection"),
   Request("Request"),
   RequestData("Request Data"),
   Response("Response"),
   ResponseData("Response Data"),
   Output("Output");

   private final String label;

   private WebClientGroup(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WebClientGroup[] $values() {
      return new WebClientGroup[]{Connection, Request, RequestData, Response, ResponseData, Output};
   }
}
