package com.streamsets.pipeline.stage.destination.iothub;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   IOT_HUB_00("Error sending resource. Status: {} Reason: {}"),
   IOT_HUB_01("Error when disconnecting Azure Event Hub Client. Reason: {}"),
   IOT_HUB_02("Failed to connect : {}"),
   IOT_HUB_03("Error when closing Azure Event Hub Client. Reason: {}"),
   IOT_HUB_04("Error when adding records to error queue. Reason: {}");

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
      return new Errors[]{IOT_HUB_00, IOT_HUB_01, IOT_HUB_02, IOT_HUB_03, IOT_HUB_04};
   }
}
