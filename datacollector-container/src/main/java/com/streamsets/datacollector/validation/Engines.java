package com.streamsets.datacollector.validation;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Engines implements Label {
   DATACOLLECTOR("sdc"),
   TRANSFORMER("transformer"),
   EDGE("edge"),
   SNOWPARK("snowpark");

   private final String label;

   private Engines(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Engines[] $values() {
      return new Engines[]{DATACOLLECTOR, TRANSFORMER, EDGE, SNOWPARK};
   }
}
