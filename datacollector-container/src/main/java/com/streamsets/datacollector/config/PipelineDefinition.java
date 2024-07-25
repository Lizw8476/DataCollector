package com.streamsets.datacollector.config;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.definition.ConfigDefinitionExtractor;
import com.streamsets.datacollector.definition.ConfigGroupExtractor;
import com.streamsets.datacollector.definition.StageDefinitionExtractor;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.impl.LocalizableMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import com.streamsets.systemexplorer.api.ExplorerSchema.None;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public class PipelineDefinition {
   private final List<ConfigDefinition> configDefinitions;
   private final List<CompositeConfigDefinition> compositeConfigDefinitions;
   private final ExplorerSchema explorerSchema;
   private final List<ExplorerDefinition> explorerDefinitions;
   private final ConfigGroupDefinition groupDefinition;
   private final List<Config> defaultConfigs;
   private static final Map<String, ConfigDefinition> EXPLORER_CONFIGS = (new PipelineDefinition()).localize().getConfigDefinitions().stream().filter((c) -> {
      return c._getExplorerConfigDef() != null;
   }).collect(Collectors.toMap((c) -> {
      return "P^" + c.getName();
   }, (c) -> {
      return c;
   }));

   public static PipelineDefinition getPipelineDef() {
      return (new PipelineDefinition()).localize();
   }

   public static Map<String, ConfigDefinition> getExplorerConfigs() {
      return EXPLORER_CONFIGS;
   }

   public PipelineDefinition localize() {
      ClassLoader classLoader = this.getClass().getClassLoader();
      List<ConfigDefinition> configDefs = new ArrayList();
      Iterator var3 = this.getConfigDefinitions().iterator();

      while(var3.hasNext()) {
         ConfigDefinition configDef = (ConfigDefinition)var3.next();
         ConfigDefinition localizedConfigDef = configDef.localize(classLoader, PipelineConfigBean.class.getName() + "-bundle");
         configDefs.add(localizedConfigDef);
      }

      ConfigGroupDefinition groupDefs = StageDefinition.localizeConfigGroupDefinition(classLoader, this.getConfigGroupDefinition());
      return new PipelineDefinition(configDefs, this.compositeConfigDefinitions, this.explorerDefinitions, groupDefs);
   }

   private PipelineDefinition(List<ConfigDefinition> configDefs, List<CompositeConfigDefinition> compositeConfigDefs, List<ExplorerDefinition> explorerDefinitions, ConfigGroupDefinition groupDef) {
      this.configDefinitions = configDefs;
      this.compositeConfigDefinitions = compositeConfigDefs;
      if (explorerDefinitions.size() > 1) {
         throw new RuntimeException("PipelineDefinition error, there is more than one explorerDefinition for the same pipeline");
      } else {
         this.explorerDefinitions = explorerDefinitions;
         this.explorerSchema = ((ExplorerDefinition)explorerDefinitions.get(0)).getExplorerSchema();
         this.groupDefinition = groupDef;
         List<Config> configs = new ArrayList();
         Iterator var6 = configDefs.iterator();

         while(var6.hasNext()) {
            ConfigDefinition configDef = (ConfigDefinition)var6.next();
            configs.add(new Config(configDef.getName(), configDef.getDefaultValue()));
         }

         this.defaultConfigs = ImmutableList.copyOf(configs);
      }
   }

   private static List<ConfigDefinition> createPipelineConfigs() {
      List<ConfigDefinition> configs = ConfigDefinitionExtractor.get(PipelineConfigBean.class).extract(PipelineConfigBean.class, StageDefinitionExtractor.getGroups(PipelineConfigBean.class), "Pipeline Definition");
      StageDefinitionExtractor.resolveExplorers(PipelineConfigBean.class, configs);
      return PipelineConfigurationUtil.handleHideConfigs(PipelineConfigBean.class, configs);
   }

   private static List<CompositeConfigDefinition> createPipelineCompositeConfigs() {
      List<CompositeConfigDefinition> composites = ConfigDefinitionExtractor.get().extractComposites(PipelineConfigBean.class, StageDefinitionExtractor.getGroups(PipelineConfigBean.class), createPipelineConfigs(), "Pipeline Definition");
      return composites;
   }

   private static List<ExplorerDefinition> createPipelineExplorerDefinitions() {
      StageDef sDef = PipelineConfigBean.class.getAnnotation(StageDef.class);
      return Arrays.stream(sDef.explorers()).map((e) -> {
         try {
            return new ExplorerDefinition(e.type(), (ExplorerSchema)(e.schema() == ExplorerSchema.None.class ? None.NONE : (ExplorerSchema)e.schema().getConstructor().newInstance()), e.loader(), e.searcher());
         } catch (Exception var2) {
            throw new IllegalArgumentException(Utils.format("Could not instantiate ExplorerSchema for StageDefinition '{}': {}", new Object[]{PipelineConfigBean.class.getSimpleName()}), var2);
         }
      }).collect(Collectors.toList());
   }

   @VisibleForTesting
   PipelineDefinition() {
      this(createPipelineConfigs(), createPipelineCompositeConfigs(), createPipelineExplorerDefinitions(), ConfigGroupExtractor.get().extract(PipelineConfigBean.class, "Pipeline Definition"));
   }

   public List<ConfigDefinition> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public List<CompositeConfigDefinition> getCompositeConfigDefinitions() {
      return this.compositeConfigDefinitions;
   }

   public List<ExplorerDefinition> getExplorerDefinitions() {
      return this.explorerDefinitions;
   }

   public ConfigGroupDefinition getConfigGroupDefinition() {
      return this.groupDefinition;
   }

   public ExplorerSchema getExplorerSchema() {
      return this.explorerSchema;
   }

   public List<Config> getPipelineDefaultConfigs() {
      return this.defaultConfigs;
   }

   public String toString() {
      return Utils.format("PipelineDefinition[configDefinitions='{}']", new Object[]{this.configDefinitions});
   }
}
