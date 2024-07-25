package com.streamsets.pipeline.api;

public enum DeliveryGuarantee implements Label {
   AT_LEAST_ONCE("At Least Once"),
   AT_MOST_ONCE("At Most Once");

   private final String label;

   private DeliveryGuarantee(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DeliveryGuarantee[] $values() {
      return new DeliveryGuarantee[]{AT_LEAST_ONCE, AT_MOST_ONCE};
   }
}
