package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.Label;
import org.apache.pulsar.client.api.SubscriptionType;

public enum PulsarSubscriptionType implements Label {
   EXCLUSIVE("Exclusive", SubscriptionType.Exclusive),
   FAILOVER("Failover", SubscriptionType.Failover),
   SHARED("Shared", SubscriptionType.Shared);

   private final String label;
   private final SubscriptionType subscriptionType;

   private PulsarSubscriptionType(String label, SubscriptionType subscriptionType) {
      this.label = label;
      this.subscriptionType = subscriptionType;
   }

   public String getLabel() {
      return this.label;
   }

   public SubscriptionType getSubscriptionType() {
      return this.subscriptionType;
   }

   // $FF: synthetic method
   private static PulsarSubscriptionType[] $values() {
      return new PulsarSubscriptionType[]{EXCLUSIVE, FAILOVER, SHARED};
   }
}
