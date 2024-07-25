package com.streamsets.datacollector.config;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.creation.PipelineFragmentConfigBean;
import com.streamsets.datacollector.definition.ConfigDefinitionExtractor;
import com.streamsets.datacollector.definition.ConfigGroupExtractor;
import com.streamsets.datacollector.definition.StageDefinitionExtractor;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PipelineFragmentDefinition {
   private final List configDefinitions;
   private final ConfigGroupDefinition groupDefinition;
   private final List defaultConfigs;

   public static PipelineFragmentDefinition getPipelineFragmentDef() {
      return (new PipelineFragmentDefinition()).localize();
   }

   private PipelineFragmentDefinition localize() {
      ClassLoader classLoader = this.getClass().getClassLoader();
      List configDefs = new ArrayList();
      Iterator var3 = this.getConfigDefinitions().iterator();

      while(var3.hasNext()) {
         ConfigDefinition configDef = (ConfigDefinition)var3.next();
         configDefs.add(configDef.localize(classLoader, PipelineFragmentConfigBean.class.getName() + "-bundle"));
      }

      ConfigGroupDefinition groupDefs = StageDefinition.localizeConfigGroupDefinition(classLoader, this.getConfigGroupDefinition());
      return new PipelineFragmentDefinition(configDefs, groupDefs);
   }

   private PipelineFragmentDefinition(List configDefs, ConfigGroupDefinition groupDef) {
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

   private static List createPipelineConfigs() {
      return ConfigDefinitionExtractor.get().extract(PipelineFragmentConfigBean.class, StageDefinitionExtractor.getGroups(PipelineFragmentConfigBean.class), "Pipeline Fragment Definition");
   }

   @VisibleForTesting
   PipelineFragmentDefinition() {
      this(createPipelineConfigs(), ConfigGroupExtractor.get().extract(PipelineFragmentConfigBean.class, "Pipeline Fragment Definition"));
   }

   public List getConfigDefinitions() {
      return this.configDefinitions;
   }

   public ConfigGroupDefinition getConfigGroupDefinition() {
      return this.groupDefinition;
   }

   public List getPipelineFragmentDefaultConfigs() {
      return this.defaultConfigs;
   }

   public String toString() {
      return Utils.format("PipelineFragmentDefinition[configDefinitions='{}']", new Object[]{this.configDefinitions});
   }
}
