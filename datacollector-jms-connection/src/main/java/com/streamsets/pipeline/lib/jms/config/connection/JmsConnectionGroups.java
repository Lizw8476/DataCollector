package com.streamsets.pipeline.lib.jms.config.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum JmsConnectionGroups implements Label {
   JMS("JMS"),
   CREDENTIALS("Credentials");

   private final String label;

   private JmsConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JmsConnectionGroups[] $values() {
      return new JmsConnectionGroups[]{JMS, CREDENTIALS};
   }
}
