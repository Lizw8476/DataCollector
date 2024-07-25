package com.streamsets.datacollector.el;

import com.streamsets.pipeline.api.impl.Utils;

public class ElFunctionArgumentDefinition {
   private final String name;
   private final String type;

   public ElFunctionArgumentDefinition(String name, String type) {
      this.name = name;
      this.type = type;
   }

   public String getName() {
      return this.name;
   }

   public String getType() {
      return this.type;
   }

   public String toString() {
      return Utils.format("{}:{}", new Object[]{this.name, this.type});
   }
}
