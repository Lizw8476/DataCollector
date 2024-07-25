package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.Label;

public enum Priority implements Label {
   ZERO("0", 0),
   ONE("1", 1),
   TWO("2", 2),
   THREE("3", 3),
   FOUR("4", 4),
   FIVE("5", 5),
   SIX("6", 6),
   SEVEN("7", 7),
   EIGHT("8", 8),
   NINE("9", 9);

   private String label;
   private int priority;

   private Priority(String label, int priority) {
      this.label = label;
      this.priority = priority;
   }

   public String getLabel() {
      return this.label;
   }

   public int getPriority() {
      return this.priority;
   }

   // $FF: synthetic method
   private static Priority[] $values() {
      return new Priority[]{ZERO, ONE, TWO, THREE, FOUR, FIVE, SIX, SEVEN, EIGHT, NINE};
   }
}
