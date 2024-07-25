package com.streamsets.datacollector.util.credential;

import com.google.common.base.Strings;
import com.streamsets.datacollector.config.*;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ElUtil;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;

public class PipelineCredentialHandler {
   static final String CREDENTIAL_EL_TEMPLATE = "${credential:get('%s','%s','%s')}";
   static final String CREDENTIAL_EL_PREFIX_TEMPLATE = "${credential:get('%s',";
   private final StageLibraryTask stageLibraryTask;
   private final CredentialConfigHandler credentialConfigHandler;
   private final Predicate<Pair<ConfigDefinition, Object>> credentialConfigPredicate = (configDefinitionConfigPair) -> {
      return configDefinitionConfigPair != null && configDefinitionConfigPair.getLeft() != null && ((ConfigDefinition)configDefinitionConfigPair.getLeft()).getType().equals(Type.CREDENTIAL) && configDefinitionConfigPair.getRight() != null;
   };

   PipelineCredentialHandler(StageLibraryTask stageLibraryTask, CredentialConfigHandler credentialConfigHandler) {
      this.stageLibraryTask = stageLibraryTask;
      this.credentialConfigHandler = credentialConfigHandler;
   }

   static String generateSecretName(String pipelineId, String stageId, String configPath) {
      String secretName = "PIPELINE_VAULT_" + pipelineId;
      if (!Strings.isNullOrEmpty(stageId)) {
         secretName = secretName + "/" + stageId;
      }

      if (!Strings.isNullOrEmpty(configPath)) {
         secretName = secretName + "__" + configPath;
      }

      return secretName;
   }

   public static PipelineCredentialHandler getEncrypter(StageLibraryTask stageLibraryTask, CredentialStoresTask credentialStoresTask, Configuration configuration) {
      return new PipelineCredentialHandler(stageLibraryTask, new EncryptingCredentialConfigHandler(credentialStoresTask, configuration));
   }

   public static PipelineCredentialHandler getDecrypter(StageLibraryTask stageLibraryTask, CredentialStoresTask credentialStoresTask, Configuration configuration) {
      return new PipelineCredentialHandler(stageLibraryTask, new DecryptingCredentialConfigHandler(credentialStoresTask, configuration));
   }

   public static PipelineCredentialHandler getPlainTextScrubber(StageLibraryTask stageLibraryTask) {
      return new PipelineCredentialHandler(stageLibraryTask, (configDefinitionValue, configContext) -> {
         return !ElUtil.isElString(configDefinitionValue.getRight()) ? "" : configDefinitionValue.getRight();
      });
   }


   public void handleFragmentConfigCredentials(PipelineFragmentConfiguration pipelineConfiguration) {
      PipelineFragmentDefinition pipelineDefinition = this.stageLibraryTask.getPipelineFragment();
      ConfigContext context = new ConfigContext();
      context.setPipelineId(pipelineConfiguration.getPipelineId());
      List newConfigs = this.handleConfigCredentials(pipelineConfiguration.getConfiguration(), this.getMapOfConfigDefinitions(pipelineDefinition.getConfigDefinitions()), context.cloneContext());
      pipelineConfiguration.getConfiguration().clear();
      pipelineConfiguration.getConfiguration().addAll(newConfigs);
      pipelineConfiguration.getStages().forEach((s) -> {
         this.handleStageConfigCredentials(s, context.cloneContext());
      });

      if (pipelineConfiguration.getTestOriginStage() != null) {
         this.handleStageConfigCredentials(pipelineConfiguration.getTestOriginStage(), context.cloneContext());
      }
   }
   public void handlePipelineConfigCredentials(PipelineConfiguration pipelineConfiguration) {
      PipelineDefinition pipelineDefinition = this.stageLibraryTask.getPipeline();
      ConfigContext context = new ConfigContext();
      context.setPipelineId(pipelineConfiguration.getPipelineId());
      List newConfigs = this.handleConfigCredentials(pipelineConfiguration.getConfiguration(), this.getMapOfConfigDefinitions(pipelineDefinition.getConfigDefinitions()), context.cloneContext());
      pipelineConfiguration.getConfiguration().clear();
      pipelineConfiguration.getConfiguration().addAll(newConfigs);
      pipelineConfiguration.getStages().forEach((s) -> {
         this.handleStageConfigCredentials(s, context.cloneContext());
      });
      if (pipelineConfiguration.getErrorStage() != null) {
         this.handleStageConfigCredentials(pipelineConfiguration.getErrorStage(), context.cloneContext());
      }

      if (pipelineConfiguration.getStatsAggregatorStage() != null) {
         this.handleStageConfigCredentials(pipelineConfiguration.getStatsAggregatorStage(), context.cloneContext());
      }

      if (pipelineConfiguration.getTestOriginStage() != null) {
         this.handleStageConfigCredentials(pipelineConfiguration.getTestOriginStage(), context.cloneContext());
      }

      if (!pipelineConfiguration.getStartEventStages().isEmpty()) {
         this.handleStageConfigCredentials((StageConfiguration)pipelineConfiguration.getStartEventStages().get(0), context.cloneContext());
      }

      if (!pipelineConfiguration.getStopEventStages().isEmpty()) {
         this.handleStageConfigCredentials((StageConfiguration)pipelineConfiguration.getStopEventStages().get(0), context.cloneContext());
      }

   }

   private void handleStageConfigCredentials(StageConfiguration stageInstance, ConfigContext context) {
      context.setStageId(stageInstance.getInstanceName());
      StageDefinition stageDefinition = this.stageLibraryTask.getStage(stageInstance.getLibrary(), stageInstance.getStageName(), false);
      if (stageDefinition != null) {
         List newStageConfigs = this.handleConfigCredentials(stageInstance.getConfiguration(), this.getMapOfConfigDefinitions(stageDefinition.getConfigDefinitions()), context.cloneContext());
         stageInstance.setConfig(newStageConfigs);
         if (CollectionUtils.isNotEmpty(stageDefinition.getServices())) {
            List<ServiceDefinition> serviceDefinitions = this.stageLibraryTask.getServiceDefinitions();
            Iterator var6 = stageDefinition.getServices().iterator();

            while(var6.hasNext()) {
               ServiceDependencyDefinition serviceDependencyDefinition = (ServiceDependencyDefinition)var6.next();
               ServiceDefinition serviceDefinition = (ServiceDefinition)serviceDefinitions.stream().filter((s) -> {
                  return s.getProvides().equals(serviceDependencyDefinition.getServiceClass());
               }).findAny().orElse(null);
               ServiceConfiguration serviceConfiguration = (ServiceConfiguration)stageInstance.getServices().stream().filter((s) -> {
                  return s.getService().equals(serviceDependencyDefinition.getServiceClass());
               }).findAny().orElse(null);
               if (serviceDefinition != null && serviceConfiguration != null) {
                  List newServiceConfigs = this.handleConfigCredentials(serviceConfiguration.getConfiguration(), this.getMapOfConfigDefinitions(serviceDefinition.getConfigDefinitions()), context.cloneContext());
                  serviceConfiguration.setConfig(newServiceConfigs);
               }
            }
         }
      }

   }

   private List handleConfigCredentials(List<Config> configList, Map configDefinitionMap, ConfigContext context) {
      Map replacementConfigMap = new HashMap();
      configList.forEach((config) -> {
         if (configDefinitionMap.containsKey(config.getName())) {
            ConfigDefinition configDefinition = (ConfigDefinition)configDefinitionMap.get(config.getName());
            ConfigContext configContext = context.cloneContext();
            configContext.setConfigName(config.getName());
            if (this.credentialConfigPredicate.test(Pair.of(configDefinition, config.getValue()))) {
               replacementConfigMap.put(config.getName(), new Config(config.getName(), this.credentialConfigHandler.handleCredential(Pair.of(configDefinition, config.getValue()), configContext)));
            } else if (configDefinition.getModel() != null && configDefinition.getModel().getModelType().equals(ModelType.LIST_BEAN)) {
               Map listBeanConfigDefinitionMap = this.getMapOfConfigDefinitions(configDefinition.getModel().getConfigDefinitions());
               if (config.getValue() != null) {
                  if (config.getValue() instanceof List) {
                     List maps = (List)config.getValue();

                     for(int i = 0; i < maps.size(); ++i) {
                        ConfigContext listContext = configContext.cloneContext();
                        listContext.setConfigName(configContext.getConfigName() + "[" + i + "]");
                        this.handleListBeanConfigCredentials(listBeanConfigDefinitionMap, (Map)maps.get(i), listContext);
                     }
                  } else if (config.getValue() instanceof Map) {
                     Map listBeanConfigValue = (Map)config.getValue();
                     this.handleListBeanConfigCredentials(listBeanConfigDefinitionMap, listBeanConfigValue, context.cloneContext());
                  }
               }
            }
         }

      });
      return this.createWithNewConfigs(configList, replacementConfigMap);
   }

   private void handleListBeanConfigCredentials(Map listBeanConfigDefinitionMap, Map listBeanConfigValue, ConfigContext context) {
      Iterator var4 = listBeanConfigValue.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         String configName = (String)entry.getKey();
         Object value = entry.getValue();
         ConfigContext mapConfigContext = context.cloneContext();
         mapConfigContext.setConfigName(context.getConfigName() + "[" + configName + "]");
         ConfigDefinition listBeanConfigDefinition = (ConfigDefinition)listBeanConfigDefinitionMap.get(configName);
         if (this.credentialConfigPredicate.test(Pair.of(listBeanConfigDefinition, value))) {
            entry.setValue(this.credentialConfigHandler.handleCredential(Pair.of(listBeanConfigDefinition, value), mapConfigContext));
         }
      }

   }

   private Map getMapOfConfigDefinitions(List<ConfigDefinition> configDefinitions) {
      Map configDefinitionMap = new HashMap();
      configDefinitions.forEach((c) -> {
         configDefinitionMap.put(c.getName(), c);
      });
      return configDefinitionMap;
   }

   private List createWithNewConfigs(List configs, Map replacementConfigMap) {
      List newConfigurations = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config candidate = (Config)var4.next();
         newConfigurations.add((Config)replacementConfigMap.getOrDefault(candidate.getName(), candidate));
      }

      return newConfigurations;
   }
}
