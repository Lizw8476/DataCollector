package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.RawSourceDefinition;
import java.util.List;

public class RawSourceDefinitionJson {
   private final RawSourceDefinition rawSourceDefinition;

   public RawSourceDefinitionJson(RawSourceDefinition rawSourceDefinition) {
      this.rawSourceDefinition = rawSourceDefinition;
   }

   public String getRawSourcePreviewerClass() {
      return this.rawSourceDefinition.getRawSourcePreviewerClass();
   }

   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return BeanHelper.wrapConfigDefinitions(this.rawSourceDefinition.getConfigDefinitions());
   }

   public String getMimeType() {
      return this.rawSourceDefinition.getMimeType();
   }
}
