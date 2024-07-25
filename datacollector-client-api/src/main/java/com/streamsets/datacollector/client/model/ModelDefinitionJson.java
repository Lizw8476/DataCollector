package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

@ApiModel(
   description = ""
)
public class ModelDefinitionJson {
   private List<String> labels = new ArrayList<String>();
   private String valuesProviderClass = null;
   private List<String> values = new ArrayList<String>();
   private List<ConfigDefinitionJson> configDefinitions = new ArrayList<ConfigDefinitionJson>();
   private List<CompositeConfigDefinitionJson> compositeConfigDefinitions = new ArrayList<CompositeConfigDefinitionJson>();
   private String filteringConfig = null;
   private ModelTypeEnum modelType = null;

   @ApiModelProperty("")
   @JsonProperty("labels")
   public List<String> getLabels() {
      return this.labels;
   }

   public void setLabels(List<String> labels) {
      this.labels = labels;
   }

   @ApiModelProperty("")
   @JsonProperty("valuesProviderClass")
   public String getValuesProviderClass() {
      return this.valuesProviderClass;
   }

   public void setValuesProviderClass(String valuesProviderClass) {
      this.valuesProviderClass = valuesProviderClass;
   }

   @ApiModelProperty("")
   @JsonProperty("values")
   public List<String> getValues() {
      return this.values;
   }

   public void setValues(List<String> values) {
      this.values = values;
   }

   @ApiModelProperty("")
   @JsonProperty("configDefinitions")
   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public void setConfigDefinitions(List<ConfigDefinitionJson> configDefinitions) {
      this.configDefinitions = configDefinitions;
   }

   @ApiModelProperty("")
   @JsonProperty("compositeConfigDefinitions")
   public List<CompositeConfigDefinitionJson> getCompositeConfigDefinitions() {
      return this.compositeConfigDefinitions;
   }

   public ModelDefinitionJson setCompositeConfigDefinitions(List<CompositeConfigDefinitionJson> compositeConfigDefinitions) {
      this.compositeConfigDefinitions = compositeConfigDefinitions;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("modelType")
   public ModelTypeEnum getModelType() {
      return this.modelType;
   }

   public void setModelType(ModelTypeEnum modelType) {
      this.modelType = modelType;
   }

   @ApiModelProperty("")
   @JsonProperty("filteringConfig")
   public String getFilteringConfig() {
      return this.filteringConfig;
   }

   public void setFilteringConfig(String filteringConfig) {
      this.filteringConfig = filteringConfig;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class ModelDefinitionJson {\n");
      sb.append("    labels: ").append(StringUtil.toIndentedString(this.labels)).append("\n");
      sb.append("    valuesProviderClass: ").append(StringUtil.toIndentedString(this.valuesProviderClass)).append("\n");
      sb.append("    values: ").append(StringUtil.toIndentedString(this.values)).append("\n");
      sb.append("    configDefinitions: ").append(StringUtil.toIndentedString(this.configDefinitions)).append("\n");
      sb.append("    modelType: ").append(StringUtil.toIndentedString(this.modelType)).append("\n");
      sb.append("    filteringConfig: ").append(StringUtil.toIndentedString(this.filteringConfig)).append("\n");
      sb.append("}");
      return sb.toString();
   }

   public static enum ModelTypeEnum {
      FIELD_SELECTOR_MULTI_VALUE("FIELD_SELECTOR_MULTI_VALUE"),
      FIELD_SELECTOR("FIELD_SELECTOR"),
      FIELD_VALUE_CHOOSER("FIELD_VALUE_CHOOSER"),
      VALUE_CHOOSER("VALUE_CHOOSER"),
      MULTI_VALUE_CHOOSER("MULTI_VALUE_CHOOSER"),
      PREDICATE("PREDICATE"),
      LIST_BEAN("LIST_BEAN");

      private String value;

      private ModelTypeEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static ModelTypeEnum[] $values() {
         return new ModelTypeEnum[]{FIELD_SELECTOR_MULTI_VALUE, FIELD_SELECTOR, FIELD_VALUE_CHOOSER, VALUE_CHOOSER, MULTI_VALUE_CHOOSER, PREDICATE, LIST_BEAN};
      }
   }
}
