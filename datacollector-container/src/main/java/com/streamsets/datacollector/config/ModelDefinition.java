package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class ModelDefinition {
   private final ModelType modelType;
   private final String valuesProviderClass;
   private final List<ConfigDefinition> configDefinitions;
   private final Map<String, ConfigDefinition> configDefinitionsAsMap;
   private List<String> values;
   private List<String> labels;
   private final List<CompositeConfigDefinition> compositeConfigDefinitions;
   private final Class listBeanClass;
   private final String filteringConfig;

   public static ModelDefinition localizedValueChooser(ModelDefinition model, List<String> values, List<String> labels) {
      return new ModelDefinition(model.getModelType(), model.getValuesProviderClass(), values, labels, model.getListBeanClass(), model.getConfigDefinitions(), model.getCompositeConfigDefinitions(), model.getFilteringConfig());
   }

   public static ModelDefinition localizedComplexField(ModelDefinition model, List<ConfigDefinition> configDefs) {
      return new ModelDefinition(model.getModelType(), model.getValuesProviderClass(), model.getValues(), model.getLabels(), model.getListBeanClass(), configDefs, model.getCompositeConfigDefinitions(), model.getFilteringConfig());
   }

   public ModelDefinition(ModelType modelType, String valuesProviderClass,
                          List<String> values,
                          List<String> labels,
                          Class listBeanClass,
                          List<ConfigDefinition> configDefinitions, List<CompositeConfigDefinition> compositeConfigDefinitions, String filteringConfig) {
      this.modelType = modelType;
      this.valuesProviderClass = valuesProviderClass;
      this.configDefinitions = configDefinitions;
      this.compositeConfigDefinitions = compositeConfigDefinitions;
      this.configDefinitionsAsMap = new HashMap<>();
      if (configDefinitions != null) {
         Iterator var9 = configDefinitions.iterator();

         while(var9.hasNext()) {
            ConfigDefinition def = (ConfigDefinition)var9.next();
            this.configDefinitionsAsMap.put(def.getName(), def);
         }
      }

      this.values = values;
      this.labels = labels;
      this.listBeanClass = listBeanClass;
      this.filteringConfig = filteringConfig;
   }

   public ModelType getModelType() {
      return this.modelType;
   }

   public List<String> getValues() {
      return this.values;
   }

   public List<String> getLabels() {
      return this.labels;
   }

   public String getValuesProviderClass() {
      return this.valuesProviderClass;
   }

   public void setValues(List<String> values) {
      this.values = values;
   }

   public void setLabels(List<String> labels) {
      this.labels = labels;
   }

   public Class getListBeanClass() {
      return this.listBeanClass;
   }

   public List<ConfigDefinition> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public List<CompositeConfigDefinition> getCompositeConfigDefinitions() {
      return this.compositeConfigDefinitions;
   }

   public Map<String, ConfigDefinition> getConfigDefinitionsAsMap() {
      return this.configDefinitionsAsMap;
   }

   public String getFilteringConfig() {
      return this.filteringConfig;
   }

   public String toString() {
      return Utils.format("ModelDefinition[type='{}' valuesProviderClass='{}' values='{}' filteringConfig='{}']", new Object[]{this.getModelType(), this.getValuesProviderClass(), this.getValues(), this.getFilteringConfig()});
   }
}
