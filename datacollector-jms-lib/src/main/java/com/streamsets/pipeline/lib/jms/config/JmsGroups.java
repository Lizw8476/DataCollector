package com.streamsets.pipeline.lib.jms.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum JmsGroups implements Label {
   JMS("JMS"),
   CREDENTIALS("Credentials");

   private final String label;

   private JmsGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JmsGroups[] $values() {
      return new JmsGroups[]{JMS, CREDENTIALS};
   }
}
