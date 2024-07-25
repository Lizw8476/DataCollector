package com.streamsets.pipeline.stage.processor.httprouter;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   HTTP_ROUTER_00("The HTTP Router must include at least one output stream"),
   HTTP_ROUTER_01("The number of router config '{}' does not match the number of output streams '{}'"),
   HTTP_ROUTER_02("Record '{}' with method '{}' and path '{}' does not match any router configs"),
   HTTP_ROUTER_03("The HTTP Router does not define the output stream '{}' associated with method '{}' and parameter '{}'");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{HTTP_ROUTER_00, HTTP_ROUTER_01, HTTP_ROUTER_02, HTTP_ROUTER_03};
   }
}
