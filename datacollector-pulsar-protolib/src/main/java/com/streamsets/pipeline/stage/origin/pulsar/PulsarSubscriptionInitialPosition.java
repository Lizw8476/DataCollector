package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.Label;
import org.apache.pulsar.client.api.SubscriptionInitialPosition;

public enum PulsarSubscriptionInitialPosition implements Label {
   EARLIEST("Earliest", SubscriptionInitialPosition.Earliest),
   LATEST("Latest", SubscriptionInitialPosition.Latest);

   private final String label;
   private final SubscriptionInitialPosition subscriptionInitialPosition;

   private PulsarSubscriptionInitialPosition(String label, SubscriptionInitialPosition subscriptionInitialPosition) {
      this.label = label;
      this.subscriptionInitialPosition = subscriptionInitialPosition;
   }

   public String getLabel() {
      return this.label;
   }

   public SubscriptionInitialPosition getSubscriptionInitialPosition() {
      return this.subscriptionInitialPosition;
   }

   // $FF: synthetic method
   private static PulsarSubscriptionInitialPosition[] $values() {
      return new PulsarSubscriptionInitialPosition[]{EARLIEST, LATEST};
   }
}
