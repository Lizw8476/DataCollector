package com.streamsets.pipeline.lib.util;

public enum EngineTypes {
   TRANSFORMER("transformer"),
   EDGE("edge"),
   SNOWPARK("snowpark"),
   DATACOLLECTOR("sdc");

   public final String productName;

   private EngineTypes(String productName) {
      this.productName = productName;
   }

   // $FF: synthetic method
   private static EngineTypes[] $values() {
      return new EngineTypes[]{TRANSFORMER, EDGE, SNOWPARK, DATACOLLECTOR};
   }
}
