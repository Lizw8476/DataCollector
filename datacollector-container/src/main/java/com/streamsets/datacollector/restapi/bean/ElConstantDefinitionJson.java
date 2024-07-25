package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.el.ElConstantDefinition;
import com.streamsets.pipeline.api.impl.Utils;

public class ElConstantDefinitionJson {
   private final ElConstantDefinition elConstantDefinition;

   public ElConstantDefinitionJson(ElConstantDefinition elConstantDefinition) {
      Utils.checkNotNull(elConstantDefinition, "elConstantDefinition");
      this.elConstantDefinition = elConstantDefinition;
   }

   public String getName() {
      return this.elConstantDefinition.getName();
   }

   public String getDescription() {
      return this.elConstantDefinition.getDescription();
   }

   public String getReturnType() {
      return this.elConstantDefinition.getReturnType();
   }
}
