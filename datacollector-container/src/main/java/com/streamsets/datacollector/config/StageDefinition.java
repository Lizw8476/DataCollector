package com.streamsets.datacollector.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.creation.StageConfigBean;
import com.streamsets.datacollector.restapi.bean.EventDefinitionJson;
import com.streamsets.datacollector.restapi.bean.ExplorerDefinitionJson;
import com.streamsets.datacollector.stagelibrary.ClassLoaderStageLibraryTask;
import com.streamsets.pipeline.SDCClassLoader;
import com.streamsets.pipeline.api.*;
import com.streamsets.pipeline.api.impl.LocalizableMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class StageDefinition implements PrivateClassLoaderDefinition {
   private final StageLibraryDefinition libraryDefinition;
   private final boolean privateClassLoader;
   private final ClassLoader classLoader;
   private final Class klass;
   private final String name;
   private final int version;
   private final String label;
   private final String description;
   private final StageType type;
   private final boolean errorStage;
   private final boolean statsAggregatorStage;
   private final boolean pipelineLifecycleStage;
   private final boolean preconditions;
   private final boolean onRecordError;
   private final boolean connectionVerifierStage;
   private final RawSourceDefinition rawSourceDefinition;
   private final List<ConfigDefinition> configDefinitions;
   private final List<CompositeConfigDefinition> compositeConfigDefinitions;
   private final Map<String, ConfigDefinition> configDefinitionsMap;
   private final String icon;
   private final String color;
   private final ConfigGroupDefinition configGroupDefinition;
   private final boolean variableOutputStreams;
   private final int outputStreams;
   private final String outputStreamLabelProviderClass;
   private List<String> outputStreamLabels;
   private final List<ExecutionMode> executionModes;
   private final boolean recordsByRef;
   private final StageUpgrader upgrader;
   private final List<String> libJarsRegex;
   private final boolean resetOffset;
   private final String onlineHelpRefUrl;
   private final boolean offsetCommitTrigger;
   private final boolean producesEvents;
   private final List<ServiceDependencyDefinition> services;
   private final List<HideStage.Type> hideStage;
   private final StageDef stageDef;
   private final boolean sendsResponse;
   private final boolean beta;
   private final int inputStreams;
   private final String inputStreamLabelProviderClass;
   private List<String> inputStreamLabels;
   private List<Class> eventDefs;
   private final boolean bisectable;
   private String yamlUpgrader;
   private List<String> tags;
   private ExplorerSchema explorerSchema;
   private boolean explorerLoad;
   private List<ExplorerDefinition> explorerDefinitions;
   private String dynamicLabel;
   private static final String STAGE_LABEL = "stageLabel";
   private static final String STAGE_DESCRIPTION = "stageDescription";
   private static final String SYSTEM_CONFIGS_RB = StageConfigBean.class.getName() + "-bundle";
   private static final Logger LOG = LoggerFactory.getLogger(StageDefinition.class);

   private String getColorIcon() {
      if (stageDef == null) {
         return this.icon;
      }
      String ret = null;
      switch (this.type) {
         case SOURCE:
            ret = "Origin_";
            break;
         case PROCESSOR:
            ret = "Processor_";
            break;
         case TARGET:
            ret = "Destination_";
            break;
         case EXECUTOR:
            ret = "Executor_";
            break;
         case PIPELINE:
            ret = "Pipeline_";
            break;
      }
      return ret + this.stageDef.label().replaceAll(" ", "_") + ".png";
   }
   private StageDefinition(StageDef stageDef, StageLibraryDefinition libraryDefinition, boolean privateClassLoader, ClassLoader classLoader,
                           Class klass, String name, int version, String label, String description, StageType type, boolean errorStage,
                           boolean preconditions, boolean onRecordError, boolean connectionVerifierStage,
                           List<ConfigDefinition> configDefinitions, List<CompositeConfigDefinition> compositeConfigDefinitions, RawSourceDefinition rawSourceDefinition,
                           String icon, ConfigGroupDefinition configGroupDefinition, boolean variableOutputStreams, int outputStreams,
                           List<String> outputStreamLabels, List<ExecutionMode> executionModes, boolean recordsByRef, StageUpgrader upgrader,
                           List<String> libJarsRegex,
                           boolean resetOffset, String onlineHelpRefUrl, boolean statsAggregatorStage, boolean pipelineLifecycleStage,
                           boolean offsetCommitTrigger, boolean producesEvents, List<ServiceDependencyDefinition> services, List<HideStage.Type> hideStage, boolean sendsResponse, boolean beta,
                           int inputStreams, String inputStreamLabelProviderClass, List<String> inputStreamLabels, boolean bisectable, List<Class> eventDefs,
                           String yamlUpgrader, List<String> tags, ExplorerSchema explorerSchema, boolean explorerLoad, List<ExplorerDefinition> explorerDefinitions,
                           String dynamicLabel) {
      this.stageDef = stageDef;
      this.libraryDefinition = libraryDefinition;
      this.privateClassLoader = privateClassLoader;
      this.classLoader = classLoader;
      this.klass = klass;
      this.name = name;
      this.version = version;
      this.label = label;
      this.description = description;
      this.type = type;
      this.errorStage = errorStage;
      this.preconditions = preconditions;
      this.onRecordError = onRecordError;
      this.connectionVerifierStage = connectionVerifierStage;
      this.configDefinitions = configDefinitions;
      this.compositeConfigDefinitions = compositeConfigDefinitions;
      this.rawSourceDefinition = rawSourceDefinition;
      this.onlineHelpRefUrl = onlineHelpRefUrl;
      this.statsAggregatorStage = statsAggregatorStage;
      this.pipelineLifecycleStage = pipelineLifecycleStage;
      this.configDefinitionsMap = new HashMap();
      Iterator var48 = configDefinitions.iterator();

      while(true) {
         ModelDefinition modelDefinition;
         do {
            do {
               if (!var48.hasNext()) {
                  this.icon = icon;
                  this.color = getColorIcon();
                  this.configGroupDefinition = configGroupDefinition;
                  this.variableOutputStreams = variableOutputStreams;
                  this.outputStreams = outputStreams;
                  this.outputStreamLabels = outputStreamLabels;
                  this.outputStreamLabelProviderClass = null;
                  this.executionModes = executionModes;
                  this.recordsByRef = recordsByRef;
                  this.upgrader = upgrader;
                  this.libJarsRegex = libJarsRegex;
                  this.resetOffset = resetOffset;
                  this.offsetCommitTrigger = offsetCommitTrigger;
                  this.producesEvents = producesEvents;
                  this.services = Collections.unmodifiableList(services);
                  this.hideStage = Collections.unmodifiableList(hideStage);
                  this.sendsResponse = sendsResponse;
                  this.beta = beta;
                  this.inputStreams = inputStreams;
                  this.inputStreamLabelProviderClass = inputStreamLabelProviderClass;
                  this.inputStreamLabels = inputStreamLabels;
                  this.bisectable = bisectable;
                  this.eventDefs = eventDefs;
                  this.yamlUpgrader = yamlUpgrader;
                  this.tags = tags;
                  this.explorerSchema = explorerSchema;
                  this.explorerLoad = explorerLoad;
                  this.explorerDefinitions = Collections.unmodifiableList(new ArrayList(explorerDefinitions));
                  this.dynamicLabel = dynamicLabel;
                  return;
               }

               ConfigDefinition conf = (ConfigDefinition)var48.next();
               this.configDefinitionsMap.put(conf.getName(), conf);
               modelDefinition = conf.getModel();
            } while(modelDefinition == null);
         } while(modelDefinition.getConfigDefinitions() == null);

         Iterator var51 = modelDefinition.getConfigDefinitions().iterator();

         while(var51.hasNext()) {
            ConfigDefinition configDefinition = (ConfigDefinition)var51.next();
            this.configDefinitionsMap.put(configDefinition.getName(), configDefinition);
         }
      }
   }

   public StageDefinition(StageDefinition def, ClassLoader classLoader) {
      this.stageDef = def.stageDef;
      this.libraryDefinition = def.libraryDefinition;
      this.privateClassLoader = def.privateClassLoader;
      this.classLoader = classLoader;

      try {
         this.klass = classLoader.loadClass(def.getClassName());
      } catch (Exception var4) {
         throw new Error(var4);
      }

      this.name = def.name;
      this.version = def.version;
      this.label = def.label;
      this.description = def.description;
      this.type = def.type;
      this.errorStage = def.errorStage;
      this.preconditions = def.preconditions;
      this.onRecordError = def.onRecordError;
      this.connectionVerifierStage = def.connectionVerifierStage;
      this.configDefinitions = def.configDefinitions;
      this.compositeConfigDefinitions = def.compositeConfigDefinitions;
      this.rawSourceDefinition = def.rawSourceDefinition;
      this.configDefinitionsMap = def.configDefinitionsMap;
      this.icon = def.icon;
      this.color = getColorIcon();
      this.configGroupDefinition = def.configGroupDefinition;
      this.variableOutputStreams = def.variableOutputStreams;
      this.outputStreams = def.outputStreams;
      this.outputStreamLabelProviderClass = def.outputStreamLabelProviderClass;
      this.executionModes = def.executionModes;
      this.recordsByRef = def.recordsByRef;
      this.upgrader = def.upgrader;
      this.libJarsRegex = def.libJarsRegex;
      this.resetOffset = def.resetOffset;
      this.onlineHelpRefUrl = def.onlineHelpRefUrl;
      this.statsAggregatorStage = def.statsAggregatorStage;
      this.offsetCommitTrigger = def.offsetCommitTrigger;
      this.producesEvents = def.producesEvents;
      this.pipelineLifecycleStage = def.pipelineLifecycleStage;
      this.services = def.services;
      this.hideStage = def.hideStage;
      this.sendsResponse = def.sendsResponse;
      this.beta = def.beta;
      this.inputStreams = def.inputStreams;
      this.inputStreamLabelProviderClass = def.inputStreamLabelProviderClass;
      this.inputStreamLabels = def.inputStreamLabels;
      this.bisectable = def.bisectable;
      this.yamlUpgrader = def.yamlUpgrader.isEmpty() ? null : def.yamlUpgrader;
      this.tags = def.tags;
      this.explorerSchema = def.explorerSchema;
      this.explorerLoad = def.explorerLoad;
      this.explorerDefinitions = def.explorerDefinitions;
      this.dynamicLabel = def.dynamicLabel;
   }

   public StageDefinition(StageDef stageDef, StageLibraryDefinition libraryDefinition, boolean privateClassLoader, Class klass, String name, int version, String label, String description, StageType type, boolean errorStage, boolean preconditions, boolean onRecordError, boolean connectionVerifierStage, List configDefinitions, List compositeConfigDefinitions, RawSourceDefinition rawSourceDefinition, String icon, ConfigGroupDefinition configGroupDefinition, boolean variableOutputStreams, int outputStreams, String outputStreamLabelProviderClass, List executionModes, boolean recordsByRef, StageUpgrader upgrader, List libJarsRegex, boolean resetOffset, String onlineHelpRefUrl, boolean statsAggregatorStage, boolean pipelineLifecycleStage, boolean offsetCommitTrigger, boolean producesEvents, List services, List hideStage, boolean sendsResponse, boolean beta, int inputStreams, String inputStreamLabelProviderClass, boolean bisectable, List eventDefs, String yamlUpgrader, List tags, ExplorerSchema explorerSchema, boolean explorerLoad, List explorerDefinitions, String dynamicLabel) {
      this.stageDef = stageDef;
      this.libraryDefinition = libraryDefinition;
      this.privateClassLoader = privateClassLoader;
      this.onlineHelpRefUrl = onlineHelpRefUrl;
      this.classLoader = libraryDefinition.getClassLoader();
      this.klass = klass;
      this.name = name;
      this.version = version;
      this.label = label;
      this.description = description;
      this.type = type;
      this.errorStage = errorStage;
      this.preconditions = preconditions;
      this.onRecordError = onRecordError;
      this.connectionVerifierStage = connectionVerifierStage;
      this.configDefinitions = configDefinitions;
      this.compositeConfigDefinitions = compositeConfigDefinitions;
      this.rawSourceDefinition = rawSourceDefinition;
      this.configDefinitionsMap = new HashMap();
      Iterator var46 = configDefinitions.iterator();

      while(true) {
         ModelDefinition modelDefinition;
         do {
            do {
               if (!var46.hasNext()) {
                  this.icon = icon;
                  this.color = getColorIcon();
                  this.configGroupDefinition = configGroupDefinition;
                  this.variableOutputStreams = variableOutputStreams;
                  this.outputStreams = outputStreams;
                  this.outputStreamLabelProviderClass = outputStreamLabelProviderClass;
                  this.executionModes = executionModes;
                  this.recordsByRef = recordsByRef;
                  this.upgrader = upgrader;
                  this.libJarsRegex = libJarsRegex;
                  this.resetOffset = resetOffset;
                  this.statsAggregatorStage = statsAggregatorStage;
                  this.pipelineLifecycleStage = pipelineLifecycleStage;
                  this.offsetCommitTrigger = offsetCommitTrigger;
                  this.producesEvents = producesEvents;
                  this.services = Collections.unmodifiableList(services);
                  this.hideStage = Collections.unmodifiableList(hideStage);
                  this.sendsResponse = sendsResponse;
                  this.beta = beta;
                  this.inputStreams = inputStreams;
                  this.inputStreamLabelProviderClass = inputStreamLabelProviderClass;
                  this.bisectable = bisectable;
                  this.eventDefs = eventDefs;
                  this.yamlUpgrader = yamlUpgrader;
                  this.tags = tags;
                  this.explorerSchema = explorerSchema;
                  this.explorerLoad = explorerLoad;
                  this.explorerDefinitions = explorerDefinitions;
                  this.dynamicLabel = dynamicLabel;
                  return;
               }

               ConfigDefinition conf = (ConfigDefinition)var46.next();
               this.configDefinitionsMap.put(conf.getName(), conf);
               modelDefinition = conf.getModel();
            } while(modelDefinition == null);
         } while(modelDefinition.getConfigDefinitions() == null);

         Iterator var49 = modelDefinition.getConfigDefinitions().iterator();

         while(var49.hasNext()) {
            ConfigDefinition configDefinition = (ConfigDefinition)var49.next();
            this.configDefinitionsMap.put(configDefinition.getName(), configDefinition);
         }
      }
   }

   public List<ExecutionMode> getLibraryExecutionModes() {
      return this.executionModes;
   }

   public ConfigGroupDefinition getConfigGroupDefinition() {
      return this.configGroupDefinition;
   }

   public String getLibrary() {
      return this.libraryDefinition.getName();
   }

   public String getLibraryLabel() {
      return this.libraryDefinition.getLabel();
   }

   @JsonIgnore
   public ClassLoader getStageClassLoader() {
      return this.classLoader;
   }

   public boolean isPrivateClassLoader() {
      return this.privateClassLoader;
   }

   public String getClassName() {
      return this.klass.getName();
   }

   @JsonIgnore
   public Class getStageClass() {
      return this.klass;
   }

   public String getName() {
      return this.name;
   }

   public int getVersion() {
      return this.version;
   }

   public String getLabel() {
      return this.label;
   }

   public RawSourceDefinition getRawSourceDefinition() {
      return this.rawSourceDefinition;
   }

   public String getDescription() {
      return this.description;
   }

   public StageType getType() {
      return this.type;
   }

   public boolean isErrorStage() {
      return this.errorStage;
   }

   public boolean hasPreconditions() {
      return this.preconditions;
   }

   public boolean hasOnRecordError() {
      return this.onRecordError;
   }

   public boolean isConnectionVerifierStage() {
      return this.connectionVerifierStage;
   }

   public boolean isStatsAggregatorStage() {
      return this.statsAggregatorStage;
   }

   public boolean isPipelineLifecycleStage() {
      return this.pipelineLifecycleStage;
   }

   public void addConfiguration(ConfigDefinition confDef) {
      if (this.configDefinitionsMap.containsKey(confDef.getName())) {
         throw new IllegalArgumentException(Utils.format("Stage '{}:{}:{}', configuration definition '{}' already exists", new Object[]{this.getLibrary(), this.getName(), this.getVersion(), confDef.getName()}));
      } else {
         this.configDefinitionsMap.put(confDef.getName(), confDef);
         this.configDefinitions.add(confDef);
      }
   }

   public boolean isOffsetCommitTrigger() {
      return this.offsetCommitTrigger;
   }

   public List<ConfigDefinition> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public List<CompositeConfigDefinition> getCompositeConfigDefinitions() {
      return this.compositeConfigDefinitions;
   }

   public ConfigDefinition getConfigDefinition(String configName) {
      return (ConfigDefinition)this.configDefinitionsMap.get(configName);
   }

   public Set<String> getHideConfigs() {
      HideConfigs hideConfigs = (HideConfigs)this.klass.getAnnotation(HideConfigs.class);
      Set hideConfigSet = hideConfigs != null ? ImmutableSet.copyOf(hideConfigs.value()) : Collections.emptySet();
      return (Set)hideConfigSet;
   }

   @JsonIgnore
   public Map<String, ConfigDefinition> getConfigDefinitionsMap() {
      return configDefinitionsMap;
   }

   public String toString() {
      return Utils.format("StageDefinition[library='{}' name='{}' version='{}' type='{}' class='{}']", new Object[]{this.getLibrary(), this.getName(), this.getVersion(), this.getType(), this.getStageClass()});
   }

   public String getIcon() {
      return this.icon;
   }

   public String getColor() {
      return this.color;
   }

   public boolean isVariableOutputStreams() {
      return this.variableOutputStreams;
   }

   public int getOutputStreams() {
      return this.outputStreams;
   }

   public String getOutputStreamLabelProviderClass() {
      return this.outputStreamLabelProviderClass;
   }

   public List<String> getOutputStreamLabels() {
      return this.outputStreamLabels;
   }

   public List<ExecutionMode> getExecutionModes() {
      return this.executionModes;
   }

   public List<String> getLibJarsRegex() {
      return this.libJarsRegex;
   }

   public boolean isResetOffset() {
      return this.resetOffset;
   }

   public boolean getRecordsByRef() {
      return this.recordsByRef;
   }

   @JsonIgnore
   public StageUpgrader getUpgrader() {
      return this.upgrader;
   }

   private static Map<String, String> getGroupToResourceBundle(ConfigGroupDefinition configGroupDefinition) {
      Map<String, String> map = new HashMap<>();
      for (Map.Entry<String, List<String>> entry: configGroupDefinition.getClassNameToGroupsMap().entrySet()) {
         for (String group : entry.getValue()) {
            map.put(group, entry.getKey() + "-bundle");
         }
      }

      return map;
   }

   public static ConfigGroupDefinition localizeConfigGroupDefinition(ClassLoader classLoader,
                                                                     ConfigGroupDefinition groupDefs) {
      if (groupDefs != null) {
         Map<String, List<String>> classNameToGroupsMap = groupDefs.getClassNameToGroupsMap();
         Map<String, String> groupToDefaultLabelMap = new HashMap<>();
         for (Map.Entry<String, List<String>> entry : classNameToGroupsMap.entrySet()) {
            Class groupClass;
            try {
               groupClass = classLoader.loadClass(entry.getKey());
            } catch (Exception ex) {
               throw new RuntimeException(ex);
            }
            boolean isLabel = Label.class.isAssignableFrom(groupClass);
            for (String group : entry.getValue()) {
               Enum e = Enum.valueOf(groupClass, group);
               String groupLabel = (isLabel) ? ((Label)e).getLabel() : e.name();
               groupToDefaultLabelMap.put(group, groupLabel);
            }
         }
         Map<String, String> groupBundles = getGroupToResourceBundle(groupDefs);
         List<Map<String, String>> localizedGroups = new ArrayList<>();
         for (Map<String, String> group : groupDefs.getGroupNameToLabelMapList()) {
            String groupName = group.get("name");
            Map<String, String> localizeGroup = new HashMap<>();
            localizeGroup.put("name", groupName);
            localizeGroup.put("label", new LocalizableMessage(classLoader, groupBundles.get(groupName), groupName,
                    groupToDefaultLabelMap.get(groupName), null).getLocalized());
            localizedGroups.add(localizeGroup);
         }
         groupDefs = new ConfigGroupDefinition(groupDefs.getGroupNames(), groupDefs.getClassNameToGroupsMap(),
                 localizedGroups);
      }
      return groupDefs;
   }

   public StageDefinition localize() {
      ClassLoader classLoader = this.libraryDefinition.getClassLoader();
      String rbName = this.getClassName() + "-bundle";
      LOG.info("in StageDefinition localize {} {} {} {}", classLoader, rbName, this.getLabel(), this.getDescription());
      String label = (new LocalizableMessage(classLoader, rbName, "stageLabel", this.getLabel(), (Object[])null)).getLocalized();
      String description = (new LocalizableMessage(classLoader, rbName, "stageDescription", this.getDescription(), (Object[])null)).getLocalized();
      List<ConfigDefinition> configDefs = new ArrayList();
      Iterator var6 = this.getConfigDefinitions().iterator();

      while(var6.hasNext()) {
         ConfigDefinition configDef = (ConfigDefinition)var6.next();
         if (StageConfigBean.CONFIGS.contains(configDef.getName())) {
            configDefs.add(configDef.localize(this.getClass().getClassLoader(), SYSTEM_CONFIGS_RB));
         } else {
            configDefs.add(configDef.localize(classLoader, rbName));
         }
      }

      RawSourceDefinition rawSourceDef = this.getRawSourceDefinition();
      if (rawSourceDef != null) {
         String rawSourceRbName = rawSourceDef.getRawSourcePreviewerClass() + "-bundle";
         List rawSourceConfigDefs = new ArrayList();
         Iterator var9 = rawSourceDef.getConfigDefinitions().iterator();

         while(var9.hasNext()) {
            ConfigDefinition configDef = (ConfigDefinition)var9.next();
            rawSourceConfigDefs.add(configDef.localize(classLoader, rawSourceRbName));
         }

         rawSourceDef = new RawSourceDefinition(rawSourceDef.getRawSourcePreviewerClass(), rawSourceDef.getMimeType(), rawSourceConfigDefs);
      }

      ConfigGroupDefinition groupDefs = localizeConfigGroupDefinition(classLoader, this.getConfigGroupDefinition());
      List<String> outputStreamLabels = this.getOutputStreamLabels();
      if (!this.isVariableOutputStreams() && this.getOutputStreams() > 0) {
         outputStreamLabels = this.getStreamLabels(classLoader, this.getOutputStreamLabelProviderClass(), true);
      }

      List<String> inputStreamLabels = this.getInputStreamLabels();
      if (this.getInputStreams() > 0) {
         inputStreamLabels = this.getStreamLabels(classLoader, this.getInputStreamLabelProviderClass(), true);
      }

      return new StageDefinition(this.stageDef, this.libraryDefinition, this.privateClassLoader, this.getStageClassLoader(), this.getStageClass(), this.getName(), this.getVersion(), label, description, this.getType(), this.isErrorStage(), this.hasPreconditions(), this.hasOnRecordError(), this.isConnectionVerifierStage(), configDefs, this.compositeConfigDefinitions, rawSourceDef, this.getIcon(), groupDefs, this.isVariableOutputStreams(), this.getOutputStreams(), outputStreamLabels, this.executionModes, this.recordsByRef, this.upgrader, this.libJarsRegex, this.resetOffset, this.onlineHelpRefUrl, this.statsAggregatorStage, this.pipelineLifecycleStage, this.offsetCommitTrigger, this.producesEvents, this.services, this.hideStage, this.sendsResponse, this.beta, this.inputStreams, this.inputStreamLabelProviderClass, inputStreamLabels, this.bisectable, this.eventDefs, this.yamlUpgrader, this.tags, this.explorerSchema, this.explorerLoad, this.explorerDefinitions, this.dynamicLabel);
   }

   private List<String> getStreamLabels(ClassLoader classLoader, String streamsLabelProviderClass, boolean localized) {
      List list = new ArrayList();
      if (streamsLabelProviderClass != null) {
         try {
            String rbName = localized ? streamsLabelProviderClass + "-bundle" : null;
            Class klass = classLoader.loadClass(streamsLabelProviderClass);
            boolean isLabel = Label.class.isAssignableFrom(klass);
            Object[] var8 = klass.getEnumConstants();
            int var9 = var8.length;

            for(int var10 = 0; var10 < var9; ++var10) {
               Object e = var8[var10];
               String label = isLabel ? ((Label)e).getLabel() : ((Enum)e).name();
               if (rbName != null) {
                  label = (new LocalizableMessage(classLoader, rbName, ((Enum)e).name(), label, (Object[])null)).getLocalized();
               }

               list.add(label);
            }
         } catch (Exception var13) {
            throw new RuntimeException(var13);
         }
      }

      return list;
   }

   public String getOnlineHelpRefUrl() {
      return this.onlineHelpRefUrl;
   }

   public boolean isProducingEvents() {
      return this.producesEvents;
   }

   public List<ServiceDependencyDefinition>  getServices() {
      return this.services;
   }

   public List<HideStage.Type> getHideStage() {
      return this.hideStage;
   }

   public String getOutputStreamsDrivenByConfig() {
      return this.stageDef != null ? this.stageDef.outputStreamsDrivenByConfig() : null;
   }

   @JsonIgnore
   public StageDef getStageDef() {
      return this.stageDef;
   }

   public boolean getSendsResponse() {
      return this.sendsResponse;
   }

   public boolean isBeta() {
      return this.beta;
   }

   public int getInputStreams() {
      return this.inputStreams;
   }

   public String getInputStreamLabelProviderClass() {
      return this.inputStreamLabelProviderClass;
   }

   public List<String> getInputStreamLabels() {
      return this.inputStreamLabels;
   }

   public boolean isBisectable() {
      return this.bisectable;
   }

   public List<Class> getEventDefs() {
      return this.eventDefs;
   }

   public List<String> getClassPath() {
      SDCClassLoader classLoader = (SDCClassLoader)this.getStageClassLoader();
      return (List)Arrays.stream(classLoader.getURLs()).map(URL::getFile).collect(Collectors.toList());
   }

   public String getYamlUpgrader() {
      return this.yamlUpgrader;
   }

   public List<String>  getTags() {
      return this.tags;
   }

   public ExplorerSchema getExplorerSchema() {
      return this.explorerSchema;
   }

   public boolean isExplorerLoad() {
      return this.explorerLoad;
   }

   public List<ExplorerDefinition> getExplorerDefinitions() {
      return this.explorerDefinitions;
   }

   public String getDynamicLabel() {
      return this.dynamicLabel;
   }
}
