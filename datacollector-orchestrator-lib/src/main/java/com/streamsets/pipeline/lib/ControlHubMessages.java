package com.streamsets.pipeline.lib;

import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum ControlHubMessages {
   MESSAGE_00("Handled error getting response from Control Hub"),
   MESSAGE_01("Handled exception getting response from Control Hub"),
   MESSAGE_02("Try %d to renew Control Hub security token"),
   MESSAGE_03("Successful renewal of expired Control Hub security token"),
   MESSAGE_04("Got some issues during renewal of expired Control Hub security token"),
   MESSAGE_05("Renew Control Hub issue: %s"),
   MESSAGE_06("Try %d to recover from a Control Hub unexpected HTTP status"),
   MESSAGE_07("Try %d to recover from a Control Hub unexpected exception");

   private final String message;

   private ControlHubMessages(String message) {
      this.message = message;
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static ControlHubMessages[] $values() {
      return new ControlHubMessages[]{MESSAGE_00, MESSAGE_01, MESSAGE_02, MESSAGE_03, MESSAGE_04, MESSAGE_05, MESSAGE_06, MESSAGE_07};
   }
}
