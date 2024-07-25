package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SubscriptionType implements Label {
   PUSH_TOPIC("Push Topic"),
   PLATFORM_EVENT("Platform Event"),
   CDC("Change Data Capture");

   private final String label;

   private SubscriptionType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SubscriptionType[] $values() {
      return new SubscriptionType[]{PUSH_TOPIC, PLATFORM_EVENT, CDC};
   }
}
