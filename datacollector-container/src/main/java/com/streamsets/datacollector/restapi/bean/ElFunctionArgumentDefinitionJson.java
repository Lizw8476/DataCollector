package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.el.ElFunctionArgumentDefinition;
import com.streamsets.pipeline.api.impl.Utils;

public class ElFunctionArgumentDefinitionJson {
   private final ElFunctionArgumentDefinition elFunctionArgumentDefinition;

   public ElFunctionArgumentDefinitionJson(ElFunctionArgumentDefinition elFunctionArgumentDefinition) {
      Utils.checkNotNull(elFunctionArgumentDefinition, "elFunctionArgumentDefinition");
      this.elFunctionArgumentDefinition = elFunctionArgumentDefinition;
   }

   public String getName() {
      return this.elFunctionArgumentDefinition.getName();
   }

   public String getType() {
      return this.elFunctionArgumentDefinition.getType();
   }
}
