package com.streamsets.datacollector.config;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.definition.ConfigDefinitionExtractor;
import com.streamsets.datacollector.definition.ConfigGroupExtractor;
import com.streamsets.datacollector.definition.StageDefinitionExtractor;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PipelineRulesDefinition {
   private final List<ConfigDefinition> configDefinitions;
   private final ConfigGroupDefinition groupDefinition;
   private final List<Config> defaultConfigs;

   public static PipelineRulesDefinition getPipelineRulesDef() {
      return (new PipelineRulesDefinition()).localize();
   }

   private PipelineRulesDefinition localize() {
      ClassLoader classLoader = this.getClass().getClassLoader();
      List<ConfigDefinition> configDefs = new ArrayList();
      Iterator var3 = this.getConfigDefinitions().iterator();

      while(var3.hasNext()) {
         ConfigDefinition configDef = (ConfigDefinition)var3.next();
         configDefs.add(configDef.localize(classLoader, RuleDefinitionsConfigBean.class.getName() + "-bundle"));
      }

      ConfigGroupDefinition groupDefs = StageDefinition.localizeConfigGroupDefinition(classLoader, this.getConfigGroupDefinition());
      return new PipelineRulesDefinition(configDefs, groupDefs);
   }

   private PipelineRulesDefinition(List configDefs, ConfigGroupDefinition groupDef) {
      this.configDefinitions = configDefs;
      this.groupDefinition = groupDef;
      List configs = new ArrayList();
      Iterator var4 = configDefs.iterator();

      while(var4.hasNext()) {
         ConfigDefinition configDef = (ConfigDefinition)var4.next();
         configs.add(new Config(configDef.getName(), configDef.getDefaultValue()));
      }

      this.defaultConfigs = ImmutableList.copyOf(configs);
   }

   private static List createPipelineRulesConfigs() {
      return ConfigDefinitionExtractor.get(RuleDefinitionsConfigBean.class).extract(RuleDefinitionsConfigBean.class, StageDefinitionExtractor.getGroups(RuleDefinitionsConfigBean.class), "Pipeline Definition");
   }

   @VisibleForTesting
   PipelineRulesDefinition() {
      this(createPipelineRulesConfigs(), ConfigGroupExtractor.get().extract(RuleDefinitionsConfigBean.class, "Pipeline Rules Definition"));
   }

   public List<ConfigDefinition> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public ConfigGroupDefinition getConfigGroupDefinition() {
      return this.groupDefinition;
   }

   public List<Config>  getPipelineRulesDefaultConfigs() {
      return this.defaultConfigs;
   }

   public String toString() {
      return Utils.format("PipelineRulesDefinition[configDefinitions='{}']", new Object[]{this.configDefinitions});
   }
}
