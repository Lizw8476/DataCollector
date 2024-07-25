package com.streamsets.pipeline.lib.eventhubs;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   EVENT_HUB_00("Error sending resource. Status: {} Reason: {}"),
   EVENT_HUB_01("Error when disconnecting Azure Event Hub Client. Reason: {}"),
   EVENT_HUB_02("Failed to connect : {}"),
   EVENT_HUB_03("Error closing event processor. Status: {} Reason: {}");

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
      return new Errors[]{EVENT_HUB_00, EVENT_HUB_01, EVENT_HUB_02, EVENT_HUB_03};
   }
}
