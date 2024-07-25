package com.streamsets.pipeline.lib.mqtt;

import com.streamsets.pipeline.api.Label;

public enum QualityOfService implements Label {
   AT_MOST_ONCE("At Most Once (0)", 0),
   AT_LEAST_ONCE("At Least Once (1)", 1),
   EXACTLY_ONCE("Exactly Once (2)", 2);

   private final String label;
   private final int value;

   private QualityOfService(String label, int value) {
      this.label = label;
      this.value = value;
   }

   public String getLabel() {
      return this.label;
   }

   public int getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static QualityOfService[] $values() {
      return new QualityOfService[]{AT_MOST_ONCE, AT_LEAST_ONCE, EXACTLY_ONCE};
   }
}
