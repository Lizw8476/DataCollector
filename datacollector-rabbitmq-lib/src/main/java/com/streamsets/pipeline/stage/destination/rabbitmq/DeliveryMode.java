package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.Label;

public enum DeliveryMode implements Label {
   NON_PERSISTENT("Non Persistent", 1),
   PERSISTENT("Persistent", 2);

   private String label;
   private int deliveryMode;

   private DeliveryMode(String label, int deliveryMode) {
      this.label = label;
      this.deliveryMode = deliveryMode;
   }

   public String getLabel() {
      return this.label;
   }

   public int getDeliveryMode() {
      return this.deliveryMode;
   }

   // $FF: synthetic method
   private static DeliveryMode[] $values() {
      return new DeliveryMode[]{NON_PERSISTENT, PERSISTENT};
   }
}
