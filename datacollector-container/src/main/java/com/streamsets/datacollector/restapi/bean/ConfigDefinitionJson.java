package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConstraintBean;
import com.streamsets.pipeline.api.Placeholder;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.Map;

public class ConfigDefinitionJson {
   private final ConfigDefinition configDefinition;

   public ConfigDefinitionJson(ConfigDefinition configDefinition) {
      Utils.checkNotNull(configDefinition, "configDefinition");
      this.configDefinition = configDefinition;
   }

   public String getName() {
      return this.configDefinition.getName();
   }

   public ConfigDef.Type getType() {
      return this.configDefinition.getType();
   }

   public ConfigDef.Upload getUpload() {
      return this.configDefinition.getUpload();
   }

   public String getLabel() {
      return this.configDefinition.getLabel();
   }

   public Placeholder getPlaceholder() {
      return this.configDefinition.getPlaceholder();
   }

   public String getDescription() {
      return this.configDefinition.getDescription();
   }

   public Object getDefaultValue() {
      return this.configDefinition.getDefaultValue();
   }

   public boolean isRequired() {
      return this.configDefinition.isRequired();
   }

   public String getGroup() {
      return this.configDefinition.getGroup();
   }

   public ModelDefinitionJson getModel() {
      return BeanHelper.wrapModelDefinition(this.configDefinition.getModel());
   }

   public String getFieldName() {
      return this.configDefinition.getFieldName();
   }

   public String getDependsOn() {
      return this.configDefinition.getDependsOn();
   }

   public List<Object> getTriggeredByValues() {
      return this.configDefinition.getTriggeredByValues();
   }

   public int getDisplayPosition() {
      return this.configDefinition.getDisplayPosition();
   }

   public List<String> getElFunctionDefinitionsIdx() {
      return this.configDefinition.getElFunctionDefinitionsIdx();
   }

   public List<String> getElConstantDefinitionsIdx() {
      return this.configDefinition.getElConstantDefinitionsIdx();
   }

   public long getMin() {
      return this.configDefinition.getMin();
   }

   public long getMax() {
      return this.configDefinition.getMax();
   }

   public String getMode() {
      return this.configDefinition.getMode();
   }

   public int getLines() {
      return this.configDefinition.getLines();
   }

   public List<Class> getElDefs() {
      return null;
   }

   public ConfigDef.Evaluation getEvaluation() {
      return this.configDefinition.getEvaluation();
   }

   public Map<String, List<Object>> getDependsOnMap() {
      return BeanHelper.wrapDependencyMap(this.configDefinition.getFullDependsOnMap(), true);
   }

   public Map<String, List<Object>> getExcludesOnMap() {
      return BeanHelper.wrapDependencyMap(this.configDefinition.getFullDependsOnMap(), false);
   }

   public ConfigDef.DisplayMode getDisplayMode() {
      return this.configDefinition.getDisplayMode();
   }

   public String getConnectionType() {
      return this.configDefinition.getConnectionType();
   }

   public boolean isRequiredForExplorerLoad() {
      return this.configDefinition.isRequiredForExplorerLoad();
   }

   public ExplorerConfigDefinitionJson getExplorerConfig() {
      return this.configDefinition.getExplorerConfig() == null ? null : new ExplorerConfigDefinitionJson(this.configDefinition.getExplorerConfig());
   }

   public List<ConstraintBean> getConstraints() {
      return this.configDefinition.getConstraints();
   }
}
