package com.streamsets.pipeline.lib.coap;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   COAP_00("Error sending resource. Status: {} Reason: {}"),
   COAP_01("Error sending resource. Reason: {}"),
   COAP_02("Error sending resource. Reason: Request timed out or has been rejected by the server"),
   COAP_03("Invalid Resource URL. Reason : {}");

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
      return new Errors[]{COAP_00, COAP_01, COAP_02, COAP_03};
   }
}
