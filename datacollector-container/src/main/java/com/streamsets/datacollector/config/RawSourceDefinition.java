package com.streamsets.datacollector.config;

import com.streamsets.datacollector.restapi.bean.ConfigDefinitionJson;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class RawSourceDefinition {
   private final String rawSourcePreviewerClass;
   private final String mimeType;
   List<ConfigDefinition> configDefinitions;

   public RawSourceDefinition(String rawSourcePreviewerClass, String mimeType, List configDefinitions) {
      this.rawSourcePreviewerClass = rawSourcePreviewerClass;
      this.configDefinitions = configDefinitions;
      this.mimeType = mimeType;
   }

   public String getRawSourcePreviewerClass() {
      return this.rawSourcePreviewerClass;
   }

   public List<ConfigDefinition> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public String getMimeType() {
      return this.mimeType;
   }

   public String toString() {
      return Utils.format("RawSourceDefinition[rawSourcePreviewerClass='{}' mimeType='{}']", new Object[]{this.getRawSourcePreviewerClass(), this.getMimeType()});
   }
}
