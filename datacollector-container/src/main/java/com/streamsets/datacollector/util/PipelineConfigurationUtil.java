package com.streamsets.datacollector.util;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.io.BaseEncoding;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.ModelDefinition;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.ServiceConfiguration;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.ServiceDependencyDefinition;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.DefinitionsJson;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentEnvelopeJson;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.credential.PipelineCredentialHandler;
import com.streamsets.pipeline.api.ChooserValues;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.EngineTypes;
import com.streamsets.pipeline.stage.common.emr.EmrClusterOptionChooser;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineConfigurationUtil {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineConfigurationUtil.class);
   private static final String KEY = "key";
   private static final String VALUE = "value";
   private static final String PIPELINE_ID_REGEX = "[\\W]|_";
   private static final String SPARK_PROCESSOR_STAGE = "com_streamsets_pipeline_stage_processor_spark_SparkDProcessor";

   private PipelineConfigurationUtil() {
   }

   public static String generatePipelineId(String pipelineTitle) {
      return pipelineTitle.substring(0, Math.min(pipelineTitle.length(), 10)).replaceAll("[\\W]|_", "") + UUID.randomUUID().toString();
   }

   public static Map getFlattenedStringMap(String mapName, PipelineConfiguration pipelineConf) {
      Map result = new HashMap();
      Iterator var3 = getFlattenedMap(mapName, pipelineConf.getConfiguration()).entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         result.put((String)entry.getKey(), String.valueOf(entry.getValue()));
      }

      return result;
   }

   public static Map getFlattenedMap(String mapName, List pipelineConf) {
      Map constants = new HashMap();
      if (pipelineConf != null) {
         Iterator var3 = pipelineConf.iterator();

         while(var3.hasNext()) {
            Config config = (Config)var3.next();
            if (mapName.equals(config.getName()) && config.getValue() != null) {
               Iterator var5 = ((List)config.getValue()).iterator();

               while(var5.hasNext()) {
                  Map map = (Map)var5.next();
                  constants.put((String)map.get("key"), map.get("value"));
               }

               return constants;
            }
         }
      }

      return constants;
   }

   private static PipelineConfiguration getPipelineConfiguration(String pipelineJson) throws IOException {
      ObjectMapper json = ObjectMapperFactory.getOneLine();
      PipelineConfigurationJson pipelineConfigBean = (PipelineConfigurationJson)json.readValue(pipelineJson, PipelineConfigurationJson.class);
      return BeanHelper.unwrapPipelineConfiguration(pipelineConfigBean);
   }

   public static String getSourceLibName(String pipelineJson) throws JsonParseException, JsonMappingException, IOException {
      PipelineConfiguration pipelineConf = getPipelineConfiguration(pipelineJson);
      StageConfiguration stageConfiguration = (StageConfiguration)Utils.checkNotNull(getSourceStageConf(pipelineConf), "StageConfigurationfor origin");
      return stageConfiguration.getLibrary();
   }

   public static List getSparkTransformers(String pipelineJson) throws Exception {
      PipelineConfiguration pipelineConf = getPipelineConfiguration(pipelineJson);
      return (List)pipelineConf.getStages().stream().filter((stageConfiguration) -> {
         return stageConfiguration.getStageName().equals("com_streamsets_pipeline_stage_processor_spark_SparkDProcessor");
      }).map((stageConfiguration) -> {
         String transformerClass = stageConfiguration.getConfig("sparkProcessorConfigBean.transformerClass").getValue().toString();
         List parameters = (List)stageConfiguration.getConfig("sparkProcessorConfigBean.preprocessMethodArgs").getValue();
         return new SparkTransformerConfig(transformerClass, parameters);
      }).collect(Collectors.toList());
   }

   public static List getSparkProcessorConf(String pipelineJson) throws Exception {
      PipelineConfiguration pipelineConf = getPipelineConfiguration(pipelineJson);
      return (List)pipelineConf.getStages().stream().filter((stageConfiguration) -> {
         return stageConfiguration.getStageName().equals("com_streamsets_pipeline_stage_processor_spark_SparkDProcessor");
      }).map(StageConfiguration::getLibrary).collect(Collectors.toList());
   }

   public static StageConfiguration getSourceStageConf(PipelineConfiguration pipelineConf) {
      for(int i = 0; i < pipelineConf.getStages().size(); ++i) {
         StageConfiguration stageConf = (StageConfiguration)pipelineConf.getStages().get(i);
         if (stageConf.getInputLanes().isEmpty()) {
            return stageConf;
         }
      }

      return null;
   }


   public static StageConfiguration getStageConfigurationWithDefaultValues(
           StageLibraryTask stageLibraryTask,
           String library,
           String stageName,
           String stageInstanceName,
           String labelPrefix
   ) {
      StageDefinition stageDefinition = stageLibraryTask.getStage(library, stageName, false);

      if (stageDefinition == null) {
         return null;
      }

      List<Config> configurationList = new ArrayList<>();
      for (ConfigDefinition configDefinition : stageDefinition.getConfigDefinitions()) {
         configurationList.add(getConfigWithDefaultValue(configDefinition));
      }

      List<ServiceConfiguration> serviceConfigurationList = new ArrayList<>();
      if (CollectionUtils.isNotEmpty(stageDefinition.getServices())) {
         List<ServiceDefinition> serviceDefinitions = stageLibraryTask.getServiceDefinitions();
         for(ServiceDependencyDefinition serviceDependencyDefinition: stageDefinition.getServices()) {
            ServiceDefinition serviceDefinition = serviceDefinitions.stream()
                    .filter(s -> s.getProvides().equals(serviceDependencyDefinition.getServiceClass()))
                    .findAny()
                    .orElse(null);

            if (serviceDefinition != null) {
               List<Config> serviceConfigList = new ArrayList<>();
               for (ConfigDefinition configDefinition : serviceDefinition.getConfigDefinitions()) {
                  if (serviceDependencyDefinition.getConfiguration() != null &&
                          serviceDependencyDefinition.getConfiguration().containsKey(configDefinition.getName())) {
                     serviceConfigList.add(new Config(
                             configDefinition.getName(),
                             serviceDependencyDefinition.getConfiguration().get(configDefinition.getName())
                     ));
                  } else {
                     serviceConfigList.add(getConfigWithDefaultValue(configDefinition));
                  }
               }
               serviceConfigurationList.add(new ServiceConfiguration(
                       serviceDefinition.getProvides(),
                       serviceDefinition.getVersion(),
                       serviceConfigList
               ));
            }
         }
      }

      return new StageConfiguration(
              stageInstanceName,
              library,
              stageName,
              stageDefinition.getVersion(),
              configurationList,
              ImmutableMap.of(
                      "label", labelPrefix + stageDefinition.getLabel(),
                      "stageType", stageDefinition.getType().toString()
              ),
              serviceConfigurationList,
              new ArrayList<>(),
              new ArrayList<>(),
              new ArrayList<>()
      );
   }

   private static Config getConfigWithDefaultValue(ConfigDefinition configDefinition) {
      switch (configDefinition.getType()) {
         case MODEL:
            ModelDefinition modelDefinition = configDefinition.getModel();
            switch (modelDefinition.getModelType()) {
               case FIELD_SELECTOR_MULTI_VALUE:
                  return new Config(configDefinition.getName(), Collections.emptyList());
               case LIST_BEAN:
                  Map listBeanDefaultValue = new HashMap();
                  Iterator var3 = modelDefinition.getConfigDefinitions().iterator();

                  while(var3.hasNext()) {
                     ConfigDefinition modelConfigDefinition = (ConfigDefinition)var3.next();
                     Config listBeanConfig = getConfigWithDefaultValue(modelConfigDefinition);
                     listBeanDefaultValue.put(modelConfigDefinition.getName(), listBeanConfig.getValue());
                  }

                  return new Config(configDefinition.getName(), ImmutableList.of(listBeanDefaultValue));
               default:
                  return new Config(configDefinition.getName(), configDefinition.getDefaultValue());
            }
         case MAP:
         case LIST:
            return new Config(configDefinition.getName(), Collections.emptyList());
         case BOOLEAN:
            return new Config(configDefinition.getName(), false);
         default:
            return new Config(configDefinition.getName(), configDefinition.getDefaultValue());
      }
   }

   public static PipelineEnvelopeJson getPipelineEnvelope(StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, Configuration configuration, PipelineConfiguration pipelineConfig, RuleDefinitions ruleDefinitions, boolean includeLibraryDefinitions, boolean includePlainTextCredentials, boolean includeStageIcons) {
      PipelineCredentialHandler.getDecrypter(stageLibrary, credentialStoresTask, configuration).handlePipelineConfigCredentials(pipelineConfig);
      if (!includePlainTextCredentials) {
         PipelineCredentialHandler.getPlainTextScrubber(stageLibrary).handlePipelineConfigCredentials(pipelineConfig);
      }

      PipelineEnvelopeJson pipelineEnvelope = new PipelineEnvelopeJson();
      pipelineEnvelope.setPipelineConfig(BeanHelper.wrapPipelineConfiguration(pipelineConfig));
      pipelineEnvelope.setPipelineRules(BeanHelper.wrapRuleDefinitions(ruleDefinitions));
      if (includeLibraryDefinitions) {
         DefinitionsJson definitions = new DefinitionsJson();
         List<StageDefinition> stageDefinitions = new ArrayList();
         Map stageIcons = new HashMap();
         Iterator var12 = pipelineConfig.getOriginalStages().iterator();

         StageConfiguration originStageConfig;
         while(var12.hasNext()) {
            originStageConfig = (StageConfiguration)var12.next();
            fetchStageDefinition(stageLibrary, originStageConfig, stageDefinitions, stageIcons);
         }

         if (CollectionUtils.isNotEmpty(pipelineConfig.getFragments())) {
            pipelineConfig.getFragments().forEach((pipelineFragmentConfiguration) -> {
               Iterator var4 = pipelineFragmentConfiguration.getOriginalStages().iterator();

               while(var4.hasNext()) {
                  StageConfiguration conf = (StageConfiguration)var4.next();
                  fetchStageDefinition(stageLibrary, conf, stageDefinitions, stageIcons);
               }

            });
         }

         StageConfiguration errorStageConfig = pipelineConfig.getErrorStage();
         if (errorStageConfig != null) {
            fetchStageDefinition(stageLibrary, errorStageConfig, stageDefinitions, stageIcons);
         }

         originStageConfig = pipelineConfig.getTestOriginStage();
         if (originStageConfig != null) {
            fetchStageDefinition(stageLibrary, originStageConfig, stageDefinitions, stageIcons);
         }

         StageConfiguration statsAggregatorStageConfig = pipelineConfig.getStatsAggregatorStage();
         if (statsAggregatorStageConfig != null) {
            fetchStageDefinition(stageLibrary, statsAggregatorStageConfig, stageDefinitions, stageIcons);
         }

         Iterator var15 = pipelineConfig.getStartEventStages().iterator();

         StageConfiguration stopEventStage;
         while(var15.hasNext()) {
            stopEventStage = (StageConfiguration)var15.next();
            fetchStageDefinition(stageLibrary, stopEventStage, stageDefinitions, stageIcons);
         }

         var15 = pipelineConfig.getStopEventStages().iterator();

         while(var15.hasNext()) {
            stopEventStage = (StageConfiguration)var15.next();
            fetchStageDefinition(stageLibrary, stopEventStage, stageDefinitions, stageIcons);
         }

         List stages = new ArrayList(BeanHelper.wrapStageDefinitions(stageDefinitions));
         definitions.setStages(stages);
         if (includeStageIcons) {
            definitions.setStageIcons(stageIcons);
         }

         List pipeline = new ArrayList(1);
         pipeline.add(BeanHelper.wrapPipelineDefinition(stageLibrary.getPipeline()));
         definitions.setPipeline(pipeline);
         List pipelineRules = new ArrayList(1);
         pipelineRules.add(BeanHelper.wrapPipelineRulesDefinition(stageLibrary.getPipelineRules()));
         definitions.setPipelineRules(pipelineRules);
         Map serviceByClass = (Map)stageLibrary.getServiceDefinitions().stream().collect(Collectors.toMap(ServiceDefinition::getProvides, Function.identity()));
         List pipelineServices = (List)stageDefinitions.stream().flatMap((stageDefinition) -> {
            return stageDefinition.getServices().stream();
         }).map(ServiceDependencyDefinition::getServiceClass).distinct().map((serviceClass) -> {
            return (ServiceDefinition)serviceByClass.get(serviceClass);
         }).filter(Objects::nonNull).collect(Collectors.toList());
         definitions.setServices(BeanHelper.wrapServiceDefinitions(pipelineServices));
         pipelineEnvelope.setLibraryDefinitions(definitions);
      }

      return pipelineEnvelope;
   }

   public static PipelineFragmentEnvelopeJson getPipelineFragmentEnvelope(StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, Configuration configuration, PipelineFragmentConfiguration pipelineFragmentConfig, RuleDefinitions ruleDefinitions, boolean includeLibraryDefinitions, boolean includePlainTextCredentials, boolean includeStageIcons) {
   //public static PipelineFragmentEnvelopeJson getPipelineFragmentEnvelope(StageLibraryTask stageLibrary, PipelineFragmentConfiguration pipelineFragmentConfig, RuleDefinitions ruleDefinitions, boolean includeLibraryDefinitions, boolean includeStageIcons) {
      PipelineFragmentEnvelopeJson pipelineFragmentEnvelope = new PipelineFragmentEnvelopeJson();
      pipelineFragmentEnvelope.setPipelineFragmentConfig(BeanHelper.wrapPipelineFragmentConfiguration(pipelineFragmentConfig));
      pipelineFragmentEnvelope.setPipelineRules(BeanHelper.wrapRuleDefinitions(ruleDefinitions));
      if (includeLibraryDefinitions) {
         DefinitionsJson definitions = new DefinitionsJson();
         List<StageDefinition> stageDefinitions = new ArrayList();
         Map stageIcons = new HashMap();
         Iterator var9 = pipelineFragmentConfig.getStages().iterator();

         while(var9.hasNext()) {
            StageConfiguration conf = (StageConfiguration)var9.next();
            fetchStageDefinition(stageLibrary, conf, stageDefinitions, stageIcons);
         }

         StageConfiguration originStageConfig = pipelineFragmentConfig.getTestOriginStage();
         if (originStageConfig != null) {
            fetchStageDefinition(stageLibrary, originStageConfig, stageDefinitions, stageIcons);
         }

         if (CollectionUtils.isNotEmpty(pipelineFragmentConfig.getFragments())) {
            pipelineFragmentConfig.getFragments().forEach((pipelineFragmentConfiguration) -> {
               Iterator var4 = pipelineFragmentConfiguration.getOriginalStages().iterator();

               while(var4.hasNext()) {
                  StageConfiguration conf = (StageConfiguration)var4.next();
                  fetchStageDefinition(stageLibrary, conf, stageDefinitions, stageIcons);
               }

            });
         }

         List stages = new ArrayList(BeanHelper.wrapStageDefinitions(stageDefinitions));
         definitions.setStages(stages);
         if (includeStageIcons) {
            definitions.setStageIcons(stageIcons);
         }

         List pipelineFragment = new ArrayList(1);
         pipelineFragment.add(BeanHelper.wrapPipelineFragmentDefinition(stageLibrary.getPipelineFragment()));
         definitions.setPipelineFragment(pipelineFragment);
         List pipelineRules = new ArrayList(1);
         pipelineRules.add(BeanHelper.wrapPipelineRulesDefinition(stageLibrary.getPipelineRules()));
         definitions.setPipelineRules(pipelineRules);
         Map serviceByClass = (Map)stageLibrary.getServiceDefinitions().stream().collect(Collectors.toMap(ServiceDefinition::getProvides, Function.identity()));
         List pipelineServices = (List)stageDefinitions.stream().flatMap((stageDefinition) -> {
            return stageDefinition.getServices().stream();
         }).map(ServiceDependencyDefinition::getServiceClass).distinct().map((serviceClass) -> {
            return (ServiceDefinition)serviceByClass.get(serviceClass);
         }).filter(Objects::nonNull).collect(Collectors.toList());
         definitions.setServices(BeanHelper.wrapServiceDefinitions(pipelineServices));
         pipelineFragmentEnvelope.setLibraryDefinitions(definitions);
      }

      return pipelineFragmentEnvelope;
   }

   private static void fetchStageDefinition(StageLibraryTask stageLibrary, StageConfiguration conf, List stageDefinitions, Map stageIcons) {
      String key = conf.getLibrary() + ":" + conf.getStageName();
      if (!stageIcons.containsKey(key)) {
         StageDefinition stageDefinition = stageLibrary.getStage(conf.getLibrary(), conf.getStageName(), false);
         if (stageDefinition != null) {
            stageDefinitions.add(stageDefinition);
            String iconFile = stageDefinition.getIcon();
            if (iconFile != null && iconFile.trim().length() > 0) {
               try {
                  InputStream icon = stageDefinition.getStageClassLoader().getResourceAsStream(iconFile);

                  try {
                     stageIcons.put(key, BaseEncoding.base64().encode(IOUtils.toByteArray(icon)));
                  } catch (Throwable var11) {
                     if (icon != null) {
                        try {
                           icon.close();
                        } catch (Throwable var10) {
                           var11.addSuppressed(var10);
                        }
                     }

                     throw var11;
                  }

                  if (icon != null) {
                     icon.close();
                  }
               } catch (Exception var12) {
                  LOG.debug("Failed to convert stage icons to Base64 - " + var12.getLocalizedMessage());
                  stageIcons.put(key, null);
               }
            } else {
               stageIcons.put(key, null);
            }
         }
      }

   }

   public static List<ConfigDefinition> handleHideConfigs(Class<?> klass, List<ConfigDefinition> configs) {
      HideConfigs hideConfigs = (HideConfigs)klass.getAnnotation(HideConfigs.class);
      HideConfigsFilter hideConfigsFilter = new HideConfigsFilter();
      hideConfigsFilter.filter(klass, configs, hideConfigs);
      if (!hideConfigsFilter.getRemainingHideConfigNames().isEmpty()) {
         throw new IllegalStateException(String.format("Config names marked hidden from PipelineConfig, but did not appear: %s", hideConfigsFilter.getRemainingHideConfigNames()));
      } else {
         return hideConfigsFilter.getFilteredConfigs();
      }
   }

   public static @NotNull ChooserValues getValues(Class value) throws NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException, ClassNotFoundException {
      String productName = RuntimeModule.getProductName();
      String engineTypeName = (String)Arrays.stream(EngineTypes.values()).filter((v) -> {
         return productName.equals(v.productName);
      }).map(Enum::name).findFirst().orElseThrow(() -> {
         return new IllegalArgumentException("Unknown product name " + productName);
      });
      Constructor[] var3 = value.getConstructors();
      int var4 = var3.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         Constructor constructor = var3[var5];
         if (EmrClusterOptionChooser.class.getName().equals(value.getName()) && constructor.getParameters().length == 1) {
            Object engineType = null;
            Class engineTypeClass = constructor.getParameters()[0].getType();

            try {
               engineType = Enum.valueOf(engineTypeClass, engineTypeName);
            } catch (IllegalArgumentException var10) {
            }

            if (engineType != null) {
               return (ChooserValues)constructor.newInstance(engineType);
            }
         }
      }

      return (ChooserValues)value.newInstance();
   }
}
