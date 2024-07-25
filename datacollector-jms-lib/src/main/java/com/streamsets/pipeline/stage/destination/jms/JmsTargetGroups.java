package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum JmsTargetGroups implements Label {
   JMS("JMS"),
   CREDENTIALS("Credentials");

   private final String label;

   private JmsTargetGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JmsTargetGroups[] $values() {
      return new JmsTargetGroups[]{JMS, CREDENTIALS};
   }
}
