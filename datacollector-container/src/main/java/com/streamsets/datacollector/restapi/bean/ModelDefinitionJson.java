package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.ModelDefinition;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class ModelDefinitionJson {
   private final ModelDefinition modelDefinition;

   public ModelDefinitionJson(ModelDefinition modelDefinition) {
      Utils.checkNotNull(modelDefinition, "modelDefinition");
      this.modelDefinition = modelDefinition;
   }

   public ModelTypeJson getModelType() {
      return BeanHelper.wrapModelType(this.modelDefinition.getModelType());
   }

   public List<String> getValues() {
      return this.modelDefinition.getValues();
   }

   public List<String> getLabels() {
      return this.modelDefinition.getLabels();
   }

   public String getValuesProviderClass() {
      return this.modelDefinition.getValuesProviderClass();
   }

   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return BeanHelper.wrapConfigDefinitions(this.modelDefinition.getConfigDefinitions());
   }

   public List<CompositeConfigDefinitionJson> getCompositeConfigDefinitions() {
      return BeanHelper.wrapCompositeConfigDefinitions(this.modelDefinition.getCompositeConfigDefinitions());
   }

   public String getFilteringConfig() {
      return this.modelDefinition.getFilteringConfig();
   }
}
