package com.streamsets.datacollector.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.base.Charsets;
import com.google.common.io.Resources;
import com.streamsets.datacollector.el.ElConstantDefinition;
import com.streamsets.datacollector.el.ElFunctionDefinition;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.pipeline.api.*;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.impl.LocalizableMessage;
import com.streamsets.pipeline.api.impl.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ConfigDefinition {
   private final Field configField;
   private final String name;
   private final ConfigDef.Type type;
   private final ConfigDef.Upload upload;
   private final String label;
   private final PlaceholderBean placeholder;
   private final String description;
   private Object defaultValue;
   private final boolean required;
   private final String group;
   private final String fieldName;
   private final ModelDefinition model;
   private String dependsOn;
   private List<Object> triggeredByValues;
   private final int displayPosition;
   private List<ElFunctionDefinition> elFunctionDefinitions;
   private List<ElConstantDefinition> elConstantDefinitions;
   private List<String> elFunctionDefinitionsIdx;
   private List<String> elConstantDefinitionsIdx;
   private final long min;
   private final long max;
   private final String mode;
   private final int lines;
   private List<Class> elDefs;
   private final ConfigDef.Evaluation evaluation;
   private Map<String, DependencyDescriptor> dependsOnMap;
   private ConfigDef.DisplayMode displayMode;
   private String connectionType;
   private boolean requiredForExplorerLoad;
   private boolean useForExplorerLoad;
   private ExplorerConfigDef explorerConfigDef;
   private ExplorerConfigDefinition explorerConfig;
   private final List<ConstraintBean> constraints;
   private String prefix;

   public ConfigDefinition(String name, ConfigDef.Type type, ConfigDef.Upload upload, String label, PlaceholderBean placeholder, String description, Object defaultValue, boolean required, String group, String fieldName, ModelDefinition model, String dependsOn,
                           List<Object> triggeredByValues, int displayPosition, List<ElFunctionDefinition> elFunctionDefinitions, List<ElConstantDefinition>  elConstantDefinitions,
                           long min, long max, String mode, int lines,
                           List<Class> elDefs, ConfigDef.Evaluation evaluation, Map<String, DependencyDescriptor> dependsOnMap, ConfigDef.DisplayMode displayMode,
                           String connectionType, boolean requiredForExplorerLoad,
                           boolean useForExplorerLoad, ExplorerConfigDef explorerConfig, List<ConstraintBean> constraints) {
      this(null, name, type, upload, label, placeholder, description, defaultValue, "", required, group, fieldName, model, dependsOn, triggeredByValues, displayPosition, elFunctionDefinitions, elConstantDefinitions, min, max, mode, lines, elDefs, evaluation, dependsOnMap, displayMode, connectionType, requiredForExplorerLoad, useForExplorerLoad, explorerConfig, null, constraints);
   }

   public ConfigDefinition(Field configField, String name, ConfigDef.Type type, ConfigDef.Upload upload, String label, PlaceholderBean placeholder, String description, Object defaultValue, String defaultValueFromResource, boolean required, String group, String fieldName, ModelDefinition model, String dependsOn,
                           List<Object> triggeredByValues, int displayPosition, List<ElFunctionDefinition> elFunctionDefinitions, List<ElConstantDefinition> elConstantDefinitions, long min, long max, String mode, int lines,
                           List<Class> elDefs, ConfigDef.Evaluation evaluation, Map<String, DependencyDescriptor> dependsOnMap, ConfigDef.DisplayMode displayMode, String connectionType, boolean requiredForExplorerLoad, boolean useForExplorerLoad,
                           ExplorerConfigDef explorerConfigDef, ExplorerConfigDefinition explorerConfigDefinition, List<ConstraintBean> constraints) {
      this.configField = configField;
      this.name = name;
      this.type = type;
      this.upload = upload;
      this.label = label;
      this.placeholder = placeholder;
      this.description = description;
      this.defaultValue = defaultValue;
      this.required = required;
      this.group = group;
      this.fieldName = fieldName;
      this.model = model;
      this.dependsOn = dependsOn;
      this.triggeredByValues = triggeredByValues;
      this.displayPosition = displayPosition;
      this.elFunctionDefinitions = new ArrayList<>();
      this.elFunctionDefinitionsIdx = new ArrayList<>();
      Iterator var35 = elFunctionDefinitions.iterator();

      while(var35.hasNext()) {
         ElFunctionDefinition f = (ElFunctionDefinition)var35.next();
         this.addElFunction(f);
      }

      this.elConstantDefinitions = new ArrayList<>();
      this.elConstantDefinitionsIdx = new ArrayList<>();
      var35 = elConstantDefinitions.iterator();

      while(var35.hasNext()) {
         ElConstantDefinition c = (ElConstantDefinition)var35.next();
         this.addElConstant(c);
      }

      this.min = min;
      this.max = max;
      this.mode = mode;
      this.lines = lines;
      this.elDefs = new ArrayList<>();
      this.elDefs.addAll(elDefs);
      this.evaluation = evaluation;
      this.dependsOnMap = dependsOnMap;
      this.displayMode = displayMode;
      this.connectionType = connectionType;
      this.requiredForExplorerLoad = requiredForExplorerLoad;
      this.useForExplorerLoad = useForExplorerLoad;
      this.explorerConfigDef = explorerConfigDef;
      this.explorerConfig = explorerConfigDefinition;
      this.constraints = constraints;
      if (defaultValueFromResource != null && !defaultValueFromResource.equals("")) {
         if (defaultValue != null && !defaultValue.equals("")) {
            throw new IllegalArgumentException(String.format("Can't use both defaultValue and defaultValueFromResources in the same ConfigDef:%ndefaultValue=%s, defaultValueFromResources=%s", defaultValue, defaultValueFromResource));
         }

         if (type != Type.STRING && type != Type.TEXT) {
            throw new IllegalArgumentException(String.format("Only STRING or TEXT types can have default value read in from resources:%ntype=%s, defaultValueFromResources=%s", type, defaultValueFromResource));
         }

         if (configField == null) {
            throw new IllegalArgumentException(String.format("Cannot read default value from resources when configField is null (don't know which resources):%nconfigField=%s, defaultValueFromResources=%s", configField, defaultValueFromResource));
         }

         String resourcePath = defaultValueFromResource;

         try {
            Class declaringClass = configField.getDeclaringClass();
            URL url = Resources.getResource(declaringClass, resourcePath);
            this.defaultValue = Resources.toString(url, Charsets.UTF_8);
         } catch (NullPointerException | IOException var38) {
            throw new IllegalArgumentException(String.format("Can't load resource from %s. Make sure its a relative path in \\resources of the same package.%n%s", defaultValueFromResource, var38.getMessage()));
         }
      }

   }

   public void addAutoELDefinitions(StageLibraryDefinition libraryDef) {
      Iterator var2;
      if (this.getType() == Type.MODEL && this.getModel().getModelType() == ModelType.LIST_BEAN) {
         var2 = this.getModel().getConfigDefinitions().iterator();

         while(var2.hasNext()) {
            ConfigDefinition configDef = (ConfigDefinition)var2.next();
            configDef.addAutoELDefinitions(libraryDef);
         }
      } else {
         var2 = libraryDef.getElDefs().iterator();

         while(var2.hasNext()) {
            Class klass = (Class)var2.next();
            this.addElDef(klass);
         }

         var2 = libraryDef.getElFunctionDefinitions().iterator();

         while(var2.hasNext()) {
            ElFunctionDefinition f = (ElFunctionDefinition)var2.next();
            this.addElFunction(f);
         }

         var2 = libraryDef.getElConstantDefinitions().iterator();

         while(var2.hasNext()) {
            ElConstantDefinition c = (ElConstantDefinition)var2.next();
            this.addElConstant(c);
         }
      }

   }

   private void addElDef(Class klass) {
      if (!this.elDefs.contains(klass)) {
         this.elDefs.add(klass);
      }

   }

   private void addElFunction(ElFunctionDefinition elF) {
      if (!this.elFunctionDefinitionsIdx.contains(elF.getIndex())) {
         this.elFunctionDefinitions.add(elF);
         this.elFunctionDefinitionsIdx.add(elF.getIndex());
      }

   }

   private void addElConstant(ElConstantDefinition elC) {
      if (!this.elConstantDefinitionsIdx.contains(elC.getIndex())) {
         this.elConstantDefinitions.add(elC);
         this.elConstantDefinitionsIdx.add(elC.getIndex());
      }

   }

   public Field getConfigField() {
      return this.configField;
   }

   public String getName() {
      return this.name;
   }

   public ConfigDef.Type getType() {
      return this.type;
   }

   public ConfigDef.Upload getUpload() {
      return this.upload;
   }

   public String getLabel() {
      return this.label;
   }

   public PlaceholderBean getPlaceholderBean() {
      return this.placeholder;
   }

   public Placeholder getPlaceholder() {
      return this.placeholder;
   }

   public String getDescription() {
      return this.description;
   }

   public Object getDefaultValue() {
      return this.defaultValue;
   }

   public boolean isRequired() {
      return this.required;
   }

   public String getGroup() {
      return this.group;
   }

   public ModelDefinition getModel() {
      return this.model;
   }

   public String getFieldName() {
      return this.fieldName;
   }

   public void setDependsOn(String dependsOn) {
      this.dependsOn = dependsOn;
   }

   public String getDependsOn() {
      return this.dependsOn;
   }

   public long getMin() {
      return this.min;
   }

   public long getMax() {
      return this.max;
   }

   public String getMode() {
      return this.mode;
   }

   public int getLines() {
      return this.lines;
   }

   @JsonIgnore
   public List<Class> getElDefs() {
      return this.elDefs;
   }

   public List<Object> getTriggeredByValues() {
      return this.triggeredByValues;
   }

   public void setTriggeredByValues(List<Object> triggeredByValues) {
      this.triggeredByValues = triggeredByValues;
   }

   public List<ElFunctionDefinition> getElFunctionDefinitions() {
      return this.elFunctionDefinitions;
   }

   public List<ElConstantDefinition> getElConstantDefinitions() {
      return this.elConstantDefinitions;
   }

   public List<String> getElFunctionDefinitionsIdx() {
      return this.elFunctionDefinitionsIdx;
   }

   public List<String> getElConstantDefinitionsIdx() {
      return this.elConstantDefinitionsIdx;
   }

   public int getDisplayPosition() {
      return this.displayPosition;
   }

   public Map<String, List<Object>> getDependsOnMap() {
      return BeanHelper.wrapDependencyMap(this.dependsOnMap, true);
   }

   public Map<String, DependencyDescriptor> getFullDependsOnMap() {
      return this.dependsOnMap;
   }

   public Map<String, List<Object>> getExcludesOnMap() {
      return BeanHelper.wrapDependencyMap(this.dependsOnMap, false);
   }

   public void setDependsOnMap(Map<String, List<Object>> dependsOnMap) {
      Map<String, DependencyDescriptor> dependsOnMapDescriptors = BeanHelper.unwrapDependencyMap(dependsOnMap, true);
      this.updateDependencies(dependsOnMapDescriptors, false);
   }

   public void setExcludesOnMap(Map<String, List<Object>> dependsOnMap) {
      Map<String,DependencyDescriptor> dependsOnMapDescriptors = BeanHelper.unwrapDependencyMap(dependsOnMap, false);
      this.updateDependencies(dependsOnMapDescriptors, false);
   }

   private void updateDependencies(Map<String, DependencyDescriptor> dependsOnMapPartial, boolean clearPreviousValues) {
      Map<String, DependencyDescriptor> newDependsOnMap = new HashMap<>();
      if (this.dependsOnMap != null && !clearPreviousValues) {
         newDependsOnMap.putAll(this.dependsOnMap);
      }

      newDependsOnMap.putAll(dependsOnMapPartial);
      this.dependsOnMap = newDependsOnMap;
   }

   public void setFullDependsOnMap(Map dependsOnMap) {
      this.dependsOnMap = dependsOnMap;
   }

   public ConfigDef.Evaluation getEvaluation() {
      return this.evaluation;
   }

   public String getConnectionType() {
      return this.connectionType;
   }

   public boolean isRequiredForExplorerLoad() {
      return this.requiredForExplorerLoad;
   }

   public boolean isUseForExplorerLoad() {
      return this.useForExplorerLoad;
   }

   public ExplorerConfigDef _getExplorerConfigDef() {
      return this.explorerConfigDef;
   }

   public void setExplorerConfig(ExplorerConfigDefinition explorerConfig) {
      this.explorerConfig = explorerConfig;
   }

   public ExplorerConfigDefinition getExplorerConfig() {
      return this.explorerConfig;
   }

   public List<ConstraintBean> getConstraintsBean() {
      return this.constraints;
   }

   public List<ConstraintBean> getConstraints() {
      List<ConstraintBean> constraints = new ArrayList<>();
      constraints.addAll(this.constraints);
      return constraints;
   }

   public ConfigDefinition setRequiredForExplorerLoad(boolean requiredForExplorerLoad) {
      this.requiredForExplorerLoad = requiredForExplorerLoad;
      return this;
   }

   public ConfigDefinition localize(ClassLoader classLoader, String bundle) {
      String labelKey = "configLabel." + this.getName();
      String descriptionKey = "configDescription." + this.getName();
      String label = (new LocalizableMessage(classLoader, bundle, labelKey, this.getLabel(), null)).getLocalized();
      String description = (new LocalizableMessage(classLoader, bundle, descriptionKey, this.getDescription(), null)).getLocalized();

      ModelDefinition model = this.getModel();
      if (this.getType() == Type.MODEL) {
         switch (model.getModelType()) {
            case VALUE_CHOOSER:
            case MULTI_VALUE_CHOOSER:
               try {
                  Class klass = classLoader.loadClass(model.getValuesProviderClass());
                  ChooserValues chooserValues = PipelineConfigurationUtil.getValues(klass);
                  List<String> values = chooserValues.getValues();
                  if (values != null) {
                     List<String> localizedValueChooserLabels = new ArrayList(chooserValues.getLabels());
                     String rbName = chooserValues.getResourceBundle();
                     if (rbName != null) {
                        for(int i = 0; i < values.size(); ++i) {
                           String l = (new LocalizableMessage(classLoader, rbName, values.get(i), localizedValueChooserLabels.get(i), null)).getLocalized();
                           localizedValueChooserLabels.set(i, l);
                        }
                     }

                     model = ModelDefinition.localizedValueChooser(model, values, localizedValueChooserLabels);
                  }
                  break;
               } catch (Exception var15) {
                  throw new RuntimeException(Utils.format("Could not extract localization info from '{}': {}", new Object[]{model.getValuesProviderClass(), var15.toString()}), var15);
               }
            case LIST_BEAN:
               List listBean = model.getConfigDefinitions();
               List listBeanLocalize = new ArrayList(listBean.size());
               Iterator var10 = listBean.iterator();

               while(var10.hasNext()) {
                  ConfigDefinition def = (ConfigDefinition)var10.next();
                  listBeanLocalize.add(def.localize(classLoader, bundle));
               }

               model = ModelDefinition.localizedComplexField(model, listBeanLocalize);
         }
      }

      return new ConfigDefinition(this.getConfigField(), this.getName(), this.getType(), this.getUpload(), label, this.getPlaceholderBean(), description, this.getDefaultValue(), "", this.isRequired(), this.getGroup(), this.getFieldName(), model, this.getDependsOn(), this.getTriggeredByValues(), this.getDisplayPosition(), this.getElFunctionDefinitions(), this.getElConstantDefinitions(), this.getMin(), this.getMax(), this.getMode(), this.getLines(), this.getElDefs(), this.getEvaluation(), this.getFullDependsOnMap(), this.getDisplayMode(), this.getConnectionType(), this.isRequiredForExplorerLoad(), this.isUseForExplorerLoad(), this._getExplorerConfigDef(), this.getExplorerConfig(), this.getConstraintsBean());
   }

   public String getPrefix() {
      return this.prefix;
   }

   public void setPrefix(String prefix) {
      this.prefix = prefix;
   }

   public ConfigDef.DisplayMode getDisplayMode() {
      return this.displayMode;
   }

   public String toString() {
      return Utils.format("ConfigDefinition[name='{}' type='{}' required='{}' default='{}']", new Object[]{this.getName(), this.getType(), this.isRequired(), this.getDefaultValue()});
   }

   public boolean equals(Object o) {
      return o != null && o instanceof ConfigDefinition ? this.fieldName.equals(((ConfigDefinition)o).fieldName) : false;
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.fieldName});
   }
}
