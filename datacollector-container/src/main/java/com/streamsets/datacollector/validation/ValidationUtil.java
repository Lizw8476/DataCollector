package com.streamsets.datacollector.validation;

import com.google.common.base.Joiner;
import com.google.common.base.Preconditions;
import com.google.common.base.Splitter;
import com.google.common.base.Strings;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.ConnectionConfiguration;
import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.config.DependencyDescriptor;
import com.streamsets.datacollector.config.PipelineGroups;
import com.streamsets.datacollector.config.ServiceConfiguration;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.SparkClusterType;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.UserConfigurable;
import com.streamsets.datacollector.creation.PipelineBean;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.el.ELEvaluator;
import com.streamsets.datacollector.el.ELVariables;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.record.PathElement;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.security.SecurityConfiguration;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ElUtil;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.impl.TextUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.validator.routines.UrlValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ValidationUtil {
   private static final Logger LOG = LoggerFactory.getLogger(ValidationUtil.class);
   public static final String IMPERSONATION_ALWAYS_CURRENT_USER = "hadoop.always.impersonate.current.user";
   public static final String ALLOW_KEYTAB_PROPERTY = "kerberos.pipeline.keytab.allowed";
   public static final boolean ALLOW_KEYTAB_DEFAULT = true;
   private static final Pattern CONTAINS_EXPRESSION_PATTERN = Pattern.compile(".*\\$\\{.*}.*");
   private static final Record PRECONDITION_RECORD = new RecordImpl("dummy", "dummy", (byte[])null, null);

   public static void resolveStageAlias(StageLibraryTask stageLibrary, StageConfiguration stageConf) {
      String aliasKey = Joiner.on(",").join(stageConf.getLibrary(), stageConf.getStageName(), new Object[0]);
      String aliasValue = Strings.nullToEmpty((String)stageLibrary.getStageNameAliases().get(aliasKey));
      if (LOG.isTraceEnabled()) {
         Iterator var4 = stageLibrary.getStageNameAliases().keySet().iterator();

         while(var4.hasNext()) {
            String key = (String)var4.next();
            LOG.trace("Stage Lib Alias: {} => {}", key, stageLibrary.getStageNameAliases().get(key));
         }

         LOG.trace("Looking for '{}' and found '{}'", aliasKey, aliasValue);
      }

      if (!aliasValue.isEmpty()) {
         List alias = Splitter.on(",").splitToList(aliasValue);
         if (alias.size() == 2) {
            LOG.debug("Converting '{}' to '{}'", aliasKey, aliasValue);
            stageConf.setLibrary((String)alias.get(0));
            stageConf.setStageName((String)alias.get(1));
         } else {
            LOG.error("Malformed stage alias: '{}'", aliasValue);
         }
      }

   }

   public static boolean resolveLibraryAliases(StageLibraryTask stageLibrary, List stageConfigurations) {
      StageConfiguration stageConf;
      for(Iterator var2 = stageConfigurations.iterator(); var2.hasNext(); resolveStageAlias(stageLibrary, stageConf)) {
         stageConf = (StageConfiguration)var2.next();
         String name = stageConf.getLibrary();
         if (stageLibrary.getLibraryNameAliases().containsKey(name)) {
            stageConf.setLibrary((String)stageLibrary.getLibraryNameAliases().get(name));
         }
      }

      return true;
   }

   public static void addMissingConfigsToStage(StageLibraryTask stageLibrary, StageConfiguration stageConf) {
      StageDefinition stageDef = stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
      if (stageDef != null) {
         Iterator var3 = stageDef.getConfigDefinitions().iterator();

         while(var3.hasNext()) {
            ConfigDefinition configDef = (ConfigDefinition)var3.next();
            String configName = configDef.getName();
            Config config = stageConf.getConfig(configName);
            if (config == null) {
               Object defaultValue = configDef.getDefaultValue();
               LOG.warn("Stage '{}' missing configuration '{}', adding with '{}' as default", new Object[]{stageConf.getInstanceName(), configName, defaultValue});
               config = new Config(configName, defaultValue);
               stageConf.addConfig(config);
            }
         }

         var3 = stageConf.getServices().iterator();

         while(var3.hasNext()) {
            ServiceConfiguration serviceConf = (ServiceConfiguration)var3.next();
            addMissingConfigsToService(stageLibrary, stageConf, serviceConf);
         }
      }

   }

   public static void addMissingConfigsToConnection(StageLibraryTask stageLibrary, ConnectionConfiguration connectionConf) {
      ConnectionDefinition connDef = stageLibrary.getConnection(connectionConf.getType());
      if (connDef != null) {
         Iterator var3 = connDef.getConfigDefinitions().iterator();

         while(var3.hasNext()) {
            ConfigDefinition configDef = (ConfigDefinition)var3.next();
            String configName = configDef.getName();
            Config config = connectionConf.getConfig(configName);
            if (config == null) {
               Object defaultValue = configDef.getDefaultValue();
               LOG.warn("Connection '{}' missing configuration '{}', adding with '{}' as default", new Object[]{connectionConf.getType(), configName, defaultValue});
               config = new Config(configName, defaultValue);
               connectionConf.addConfig(config);
            }
         }
      }

   }

   public static void addMissingConfigsToService(StageLibraryTask stageLibrary, StageConfiguration stageConf, ServiceConfiguration serviceConf) {
      ServiceDefinition serviceDef = stageLibrary.getServiceDefinition(serviceConf.getService(), false);
      if (serviceDef != null) {
         Iterator var4 = serviceDef.getConfigDefinitions().iterator();

         while(var4.hasNext()) {
            ConfigDefinition configDef = (ConfigDefinition)var4.next();
            String configName = configDef.getName();
            Config config = serviceConf.getConfig(configName);
            if (config == null) {
               Object defaultValue = configDef.getDefaultValue();
               LOG.warn("Service {} of stage '{}' missing configuration '{}', adding with '{}' as default", new Object[]{serviceConf.getService().getName(), stageConf.getInstanceName(), configName, defaultValue});
               config = new Config(configName, defaultValue);
               serviceConf.addConfig(config);
            }
         }
      }

   }

   public static boolean validateConnectionConfiguration(StageLibraryTask stageLibrary, ConnectionConfiguration connConf, IssueCreator issueCreator, List issues) {
      ConnectionDefinition connDef = stageLibrary.getConnection(connConf.getType());
      boolean valid;
      if (connDef == null) {
         issues.add(issueCreator.create(ValidationError.VALIDATION_0038, connConf.getType(), connConf.getVersion()));
         valid = false;
      } else {
         valid = validateComponentConfigs(connConf, connDef.getConfigDefinitions(), connDef.getConfigDefinitionsMap(), Collections.emptySet(), false, Collections.emptyMap(), issueCreator, issues);
      }

      return valid;
   }

   public static boolean validateStageConfiguration(StageLibraryTask stageLibrary, boolean shouldBeSource, StageConfiguration stageConf, boolean notOnMainCanvas, IssueCreator issueCreator, boolean isPipelineFragment, Map constants, List issues) {
      boolean preview = true;
      StageDefinition stageDef = stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
      if (stageDef == null) {
         if (stageLibrary.getLegacyStageLibs().contains(stageConf.getLibrary())) {
            issues.add(issueCreator.create(ValidationError.VALIDATION_0095, stageConf.getLibrary()));
         } else {
            issues.add(issueCreator.create(ValidationError.VALIDATION_0006, stageConf.getLibrary(), stageConf.getStageName(), stageConf.getStageVersion()));
         }

         preview = false;
      } else {
         if (shouldBeSource) {
            if (stageDef.getType() != StageType.SOURCE && !isPipelineFragment) {
               issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0003));
               preview = false;
            }
         } else if (!stageLibrary.isMultipleOriginSupported() && stageDef.getType() == StageType.SOURCE) {
            issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0004));
            preview = false;
         }

         if (!stageConf.isSystemGenerated() && !TextUtils.isValidName(stageConf.getInstanceName())) {
            issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0016, stageConf.getInstanceName(), "[0-9A-Za-z_\\s]+"));
            preview = false;
         }

         if (!notOnMainCanvas && !stageDef.getHideStage().isEmpty() && !isConnectionVerifierStage(stageDef)) {
            issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0037));
            preview = false;
         }

         Iterator var10 = stageConf.getInputLanes().iterator();

         String lane;
         while(var10.hasNext()) {
            lane = (String)var10.next();
            if (!TextUtils.isValidName(lane)) {
               issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0017, lane, "[0-9A-Za-z_\\s]+"));
               preview = false;
            }
         }

         var10 = stageConf.getOutputLanes().iterator();

         while(var10.hasNext()) {
            lane = (String)var10.next();
            if (!TextUtils.isValidName(lane)) {
               issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0018, lane, "[0-9A-Za-z_\\s]+"));
               preview = false;
            }
         }

         var10 = stageConf.getEventLanes().iterator();

         while(var10.hasNext()) {
            lane = (String)var10.next();
            if (!TextUtils.isValidName(lane)) {
               issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0100, lane, "[0-9A-Za-z_\\s]+"));
               preview = false;
            }
         }

         if (stageDef.getInputStreams() > 0 && (stageDef.getInputStreams() != stageConf.getInputLanes().size() && !isPipelineFragment || stageConf.getInputLanes().size() > stageDef.getInputStreams() && isPipelineFragment)) {
            issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0094, stageDef.getInputStreams(), stageConf.getInputLanes().size()));
         }

         switch (stageDef.getType()) {
            case SOURCE:
               if (!stageConf.getInputLanes().isEmpty()) {
                  issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0012, stageDef.getType(), stageConf.getInputLanes()));
                  preview = false;
               }

               if (!notOnMainCanvas && !stageDef.isVariableOutputStreams()) {
                  if (stageDef.getOutputStreams() != stageConf.getOutputLanes().size()) {
                     issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0015, stageDef.getOutputStreams(), stageConf.getOutputLanes().size()));
                  }
               } else if (!notOnMainCanvas && stageConf.getOutputLanes().isEmpty()) {
                  issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0032));
               }
               break;
            case PROCESSOR:
               if (!notOnMainCanvas && stageConf.getInputLanes().isEmpty() && !isPipelineFragment) {
                  issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0014, "Processor"));
                  preview = false;
                  if (PipelineFragmentConfigurationValidator.isStreamflake()) {
                     preview = true;
                  }
               }

               if (!notOnMainCanvas) {
                  if (!stageDef.isVariableOutputStreams()) {
                     if (stageDef.getOutputStreams() != stageConf.getOutputLanes().size()) {
                        issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0015, stageDef.getOutputStreams(), stageConf.getOutputLanes().size()));
                     }
                  } else if (stageConf.getOutputLanes().isEmpty()) {
                     issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0032));
                  }
               }
               break;
            case EXECUTOR:
            case TARGET:
               if (!notOnMainCanvas && stageConf.getInputLanes().isEmpty() && !isPipelineFragment) {
                  issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0014, "Target"));
                  preview = false;
                  if (PipelineFragmentConfigurationValidator.isStreamflake()) {
                     preview = true;
                  }
               }

               if (notOnMainCanvas && !stageConf.getInputLanes().isEmpty()) {
                  issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0012, "Error/Stats/Lifecycle", stageConf.getInputLanes()));
                  preview = false;
               }

               if (!stageConf.getOutputLanes().isEmpty()) {
                  issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0013, stageDef.getType(), stageConf.getOutputLanes()));
                  preview = false;
               }

               if (notOnMainCanvas && !stageConf.getEventLanes().isEmpty()) {
                  issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0036, stageDef.getType(), stageConf.getEventLanes()));
                  preview = false;
               }
               break;
            default:
               throw new IllegalStateException("Unexpected stage type " + stageDef.getType());
         }

         if (!notOnMainCanvas && stageConf.getEventLanes().size() > 1) {
            issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0101));
            preview = false;
         }

         if (!notOnMainCanvas && !stageDef.isProducingEvents() && stageConf.getEventLanes().size() > 0) {
            issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0102));
            preview = false;
         }

         preview &= validateComponentConfigs(stageConf, stageDef.getConfigDefinitions(), stageDef.getConfigDefinitionsMap(), stageDef.getHideConfigs(), stageDef.hasPreconditions(), constants, issueCreator, issues);
         Set expectedServices = (Set)stageDef.getServices().stream().map((service) -> {
            return service.getServiceClass().getName();
         }).collect(Collectors.toSet());
         Set configuredServices = (Set)stageConf.getServices().stream().map((service) -> {
            return service.getService().getName();
         }).collect(Collectors.toSet());
         ServiceConfiguration serviceConf;
         ServiceDefinition serviceDef;
         if (!expectedServices.equals(configuredServices)) {
            issues.add(issueCreator.create(stageConf.getInstanceName(), ValidationError.VALIDATION_0200, StringUtils.join(expectedServices, ","), StringUtils.join(configuredServices, ",")));
            preview = false;
         } else {
            for(Iterator var12 = stageConf.getServices().iterator(); var12.hasNext(); preview &= validateComponentConfigs(serviceConf, serviceDef.getConfigDefinitions(), serviceDef.getConfigDefinitionsMap(), Collections.emptySet(), false, constants, issueCreator.forService(serviceConf.getService().getName()), issues)) {
               serviceConf = (ServiceConfiguration)var12.next();
               serviceDef = stageLibrary.getServiceDefinition(serviceConf.getService(), false);
            }
         }
      }

      return preview;
   }

   private static boolean validateComponentConfigs(UserConfigurable component, List configs, Map definitionMap, Set hideConfigs, boolean validatePrecondition, Map constants, IssueCreator issueCreator, List issues) {
      boolean preview = true;
      Iterator var9 = configs.iterator();

      while(var9.hasNext()) {
         ConfigDefinition confDef = (ConfigDefinition)var9.next();
         Config config = component.getConfig(confDef.getName());
         if (confDef.isRequired() && (config == null || isNullOrEmpty(confDef, config))) {
            preview &= validateRequiredField(confDef, component, issueCreator, issues);
         }

         if (confDef.getType() == Type.NUMBER && !isNullOrEmpty(confDef, config)) {
            preview &= validatedNumberConfig(config, confDef, component, issueCreator, issues);
         }

         if (confDef.getType() == Type.CREDENTIAL) {
            preview &= validatedCredentialConfig(config, confDef, issueCreator, issues);
         }
      }

      var9 = component.getConfiguration().iterator();

      while(var9.hasNext()) {
         Config conf = (Config)var9.next();
         ConfigDefinition confDef = (ConfigDefinition)definitionMap.get(conf.getName());
         preview &= validateConfigDefinition(confDef, hideConfigs, conf, component, definitionMap, null, issueCreator, issues);
         if (confDef != null && validatePrecondition && confDef.getName().equals("stageRecordPreconditions")) {
            preview &= validatePreconditions(confDef, conf, constants, issueCreator, issues);
         }
      }

      return preview;
   }

   public static boolean isNullOrEmpty(ConfigDefinition confDef, Config config) {
      boolean isNullOrEmptyString = false;
      if (config == null) {
         isNullOrEmptyString = true;
      } else if (config.getValue() == null) {
         isNullOrEmptyString = true;
      } else if (confDef.getType() == Type.STRING) {
         if (((String)config.getValue()).isEmpty()) {
            isNullOrEmptyString = true;
         }
      } else if (confDef.getType() == Type.LIST && !ElUtil.isElString(config.getValue())) {
         if (((List)config.getValue()).isEmpty()) {
            isNullOrEmptyString = true;
         }
      } else if (confDef.getType() == Type.MAP && !ElUtil.isElString(config.getValue())) {
         Object value = config.getValue();
         if (value instanceof Collection) {
            if (((Collection)value).isEmpty()) {
               isNullOrEmptyString = true;
            }
         } else {
            if (!(value instanceof Map)) {
               throw new IllegalStateException(String.format("ConfigDefinition with name %s is type %s but config value class is instance of %s, with toString of %s", confDef.getName(), confDef.getType().name(), value.getClass().getName(), value.toString()));
            }

            if (((Map)value).isEmpty()) {
               isNullOrEmptyString = true;
            }
         }
      }

      return isNullOrEmptyString;
   }

   public static boolean validateRequiredField(ConfigDefinition confDef, UserConfigurable component, IssueCreator issueCreator, List issues) {
      boolean preview = true;
      if (confDef.getFullDependsOnMap().isEmpty() || configTriggered(component, confDef)) {
         issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0007));
         preview = false;
         if (PipelineFragmentConfigurationValidator.isStreamflake()) {
            preview = true;
         }
      }

      return preview;
   }

   private static boolean validatePreconditions(ConfigDefinition confDef, Config conf, Map constants, IssueCreator issueCreator, List issues) {
      boolean valid = true;
      if (conf.getValue() != null && conf.getValue() instanceof List) {
         List list = (List)conf.getValue();
         Iterator var7 = list.iterator();

         while(true) {
            while(var7.hasNext()) {
               String precondition = (String)var7.next();
               precondition = precondition.trim();
               if (precondition.startsWith("${") && precondition.endsWith("}")) {
                  ELVariables elVars = new ELVariables();
                  RecordEL.setRecordInContext(elVars, PRECONDITION_RECORD);

                  try {
                     ELEval elEval = new ELEvaluator("stageRecordPreconditions", false, constants, ConcreteELDefinitionExtractor.get(), confDef.getElDefs());
                     elEval.eval(elVars, precondition, Boolean.class);
                  } catch (ELEvalException var11) {
                     issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0081, precondition, var11.toString()));
                     valid = false;
                  }
               } else {
                  issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0080, precondition));
                  valid = false;
               }
            }

            return valid;
         }
      } else {
         return valid;
      }
   }

   private static boolean validateConfigDefinition(ConfigDefinition confDef, Set hideConfigs, Config conf, UserConfigurable stageConf, Map definitionMap, Map parentConf, IssueCreator issueCreator, List issues) {
      boolean preview = true;
      if (confDef == null && !hideConfigs.contains(conf.getName())) {
         issues.add(issueCreator.create(ValidationError.VALIDATION_0008, conf.getName()));
         return false;
      } else {
         boolean validateConfig = true;
         if (confDef != null) {
            Iterator var10 = confDef.getFullDependsOnMap().entrySet().iterator();

            while(var10.hasNext()) {
               Map.Entry dependsOnEntry = (Map.Entry)var10.next();
               if (!((DependencyDescriptor)dependsOnEntry.getValue()).getValues().isEmpty()) {
                  String dependsOn = (String)dependsOnEntry.getKey();
                  List triggeredBy = ((DependencyDescriptor)dependsOnEntry.getValue()).getValues();
                  Config dependsOnConfig = getConfig(stageConf.getConfiguration(), dependsOn);
                  if (dependsOnConfig == null && parentConf != null && parentConf.containsKey(dependsOn)) {
                     dependsOnConfig = new Config(dependsOn, parentConf.get(dependsOn));
                  }

                  if (dependsOnConfig != null && dependsOnConfig.getValue() != null) {
                     Object value = dependsOnConfig.getValue();
                     validateConfig &= triggeredByContains(((DependencyDescriptor)dependsOnEntry.getValue()).getMatch(), triggeredBy, value);
                  }
               }
            }

            if (validateConfig && conf.getValue() != null && confDef.getModel() != null) {
               preview = validateModel(stageConf, definitionMap, hideConfigs, confDef, conf, issueCreator, issues);
            }
         }

         return preview;
      }
   }

   private static Config getConfig(List configs, String name) {
      Iterator var2 = configs.iterator();

      Config config;
      do {
         if (!var2.hasNext()) {
            return null;
         }

         config = (Config)var2.next();
      } while(!config.getName().equals(name));

      return config;
   }

   private static boolean configTriggered(UserConfigurable component, ConfigDefinition confDef) {
      boolean triggered = true;

      Map.Entry dependency;
      for(Iterator var3 = confDef.getFullDependsOnMap().entrySet().iterator(); var3.hasNext(); triggered &= component.getConfig((String)dependency.getKey()) != null && triggeredByContains(((DependencyDescriptor)dependency.getValue()).getMatch(), ((DependencyDescriptor)dependency.getValue()).getValues(), component.getConfig((String)dependency.getKey()).getValue())) {
         dependency = (Map.Entry)var3.next();
      }

      return triggered;
   }

   public static boolean validatedNumberConfig(Config conf, ConfigDefinition confDef, UserConfigurable component, IssueCreator issueCreator, List issues) {
      boolean preview = true;
      if (!configTriggered(component, confDef)) {
         return true;
      } else if (conf.getValue() instanceof String && ((String)conf.getValue()).startsWith("${") && ((String)conf.getValue()).endsWith("}")) {
         return true;
      } else if (!(conf.getValue() instanceof Long) && !(conf.getValue() instanceof Integer) && !(conf.getValue() instanceof Double)) {
         issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0009, confDef.getType()));
         return false;
      } else {
         Double value = ((Number)conf.getValue()).doubleValue();
         if (value > (double)confDef.getMax()) {
            issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0034, confDef.getLabel(), confDef.getMax()));
            preview = false;
         }

         if (value < (double)confDef.getMin()) {
            issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0035, confDef.getLabel(), confDef.getMin()));
            preview = false;
         }

         return preview;
      }
   }

   public static boolean validatedCredentialConfig(Config conf, ConfigDefinition confDef, IssueCreator issueCreator, List issues) {
      boolean preview = true;
      if (confDef.getConfigField().getType() != CredentialValue.class) {
         issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0097, conf.getName(), confDef.getConfigField().getType().getName(), Type.CREDENTIAL.name()));
         preview = false;
      }

      return preview;
   }

   private static boolean triggeredByContains(Boolean match, List triggeredBy, Object value) {
      return match ? triggeredByContainsMatch(triggeredBy, value) : triggeredByContainsDontMatch(triggeredBy, value);
   }

   private static boolean triggeredByContainsMatch(List triggeredBy, Object value) {
      boolean contains = false;
      Iterator var3 = triggeredBy.iterator();

      while(var3.hasNext()) {
         Object object = var3.next();
         if (String.valueOf(object).equals(String.valueOf(value))) {
            contains = true;
            break;
         }
      }

      return contains;
   }

   private static boolean triggeredByContainsDontMatch(List triggeredBy, Object value) {
      boolean notContains = true;
      Iterator var3 = triggeredBy.iterator();

      while(var3.hasNext()) {
         Object object = var3.next();
         if (String.valueOf(object).equals(String.valueOf(value))) {
            notContains = false;
            break;
         }
      }

      return notContains;
   }

   private static boolean validateModel(UserConfigurable stageConf, Map definitionMap, Set hideConfigs, ConfigDefinition confDef, Config conf, IssueCreator issueCreator, List issues) {
      boolean preview = true;
      Iterator var9;
      Map map;
      switch (confDef.getModel().getModelType()) {
         case VALUE_CHOOSER:
            if (!(conf.getValue() instanceof String) && !conf.getValue().getClass().isEnum()) {
               issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0009, "String"));
               preview = false;
            }
            break;
         case FIELD_SELECTOR:
            if (!(conf.getValue() instanceof String)) {
               issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0009, "String"));
               preview = false;
            } else {
               String fieldPath = (String)conf.getValue();
               preview &= validatePath(confDef, issueCreator, issues, fieldPath);
            }
            break;
         case FIELD_SELECTOR_MULTI_VALUE:
            if (!(conf.getValue() instanceof List)) {
               issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0009, "List"));
               preview = false;
               break;
            } else {
               List fieldPaths = (List)conf.getValue();
               var9 = fieldPaths.iterator();

               do {
                  if (!var9.hasNext()) {
                     return preview;
                  }

                  String fieldPath = (String)var9.next();
                  preview &= validatePath(confDef, issueCreator, issues, fieldPath);
               } while(preview);

               return preview;
            }
         case LIST_BEAN:
            if (conf.getValue() != null) {
               Map configDefinitionsMap = new HashMap();
               var9 = confDef.getModel().getConfigDefinitions().iterator();

               while(var9.hasNext()) {
                  ConfigDefinition c = (ConfigDefinition)var9.next();
                  configDefinitionsMap.put(c.getName(), c);
               }

               if (conf.getValue() instanceof List) {
                  List maps = (List)conf.getValue();

                  for(Iterator var17 = maps.iterator(); var17.hasNext(); preview &= validateComplexConfig(configDefinitionsMap, map, stageConf, definitionMap, hideConfigs, issueCreator, issues)) {
                     map = (Map)var17.next();
                  }
               } else if (conf.getValue() instanceof Map) {
                  preview &= validateComplexConfig(configDefinitionsMap, (Map)conf.getValue(), stageConf, definitionMap, hideConfigs, issueCreator, issues);
               }
            }
            break;
         case PREDICATE:
            if (!(conf.getValue() instanceof List)) {
               issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0009, "List<Map>"));
               preview = false;
            } else {
               int count = 1;

               for(var9 = ((List)conf.getValue()).iterator(); var9.hasNext(); ++count) {
                  Object element = var9.next();
                  if (element instanceof Map) {
                     map = (Map)element;
                     if (!map.containsKey("outputLane")) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0020, count, "outputLane"));
                        preview = false;
                     } else if (map.get("outputLane") == null) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0021, count, "outputLane"));
                        preview = false;
                     } else if (!(map.get("outputLane") instanceof String)) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0022, count, "outputLane"));
                        preview = false;
                     } else if (((String)map.get("outputLane")).isEmpty()) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0023, count, "outputLane"));
                        preview = false;
                     }

                     if (!map.containsKey("predicate")) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0020, count, "condition"));
                        preview = false;
                     } else if (map.get("predicate") == null) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0021, count, "condition"));
                        preview = false;
                     } else if (!(map.get("predicate") instanceof String)) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0022, count, "condition"));
                        preview = false;
                     } else if (((String)map.get("predicate")).isEmpty()) {
                        issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0023, count, "condition"));
                        preview = false;
                     }
                  } else {
                     issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0019, count));
                     preview = false;
                  }
               }
            }
         case MULTI_VALUE_CHOOSER:
            break;
         default:
            throw new RuntimeException("Unknown model type: " + confDef.getModel().getModelType().name());
      }

      return preview;
   }

   private static boolean validatePath(ConfigDefinition confDef, IssueCreator issueCreator, List issues, String fieldPath) {
      try {
         if (fieldPath == null) {
            return false;
         } else {
            if (RuntimeModule.getProductName().equals("sdc")) {
               if (CONTAINS_EXPRESSION_PATTERN.matcher(fieldPath).matches()) {
                  return true;
               }

               PathElement.parse(fieldPath, true);
            }

            return true;
         }
      } catch (Exception var5) {
         issues.add(issueCreator.create(confDef.getGroup(), confDef.getName(), ValidationError.VALIDATION_0033, var5.toString()));
         return false;
      }
   }

   private static boolean validateComplexConfig(Map configDefinitionsMap, Map confvalue, UserConfigurable stageConf, Map definitionMap, Set hideConfigs, IssueCreator issueCreator, List issues) {
      boolean preview = true;

      ConfigDefinition configDefinition;
      Config config;
      for(Iterator var8 = confvalue.entrySet().iterator(); var8.hasNext(); preview &= validateConfigDefinition(configDefinition, hideConfigs, config, stageConf, definitionMap, confvalue, issueCreator, issues)) {
         Map.Entry entry = (Map.Entry)var8.next();
         String configName = (String)entry.getKey();
         Object value = entry.getValue();
         configDefinition = (ConfigDefinition)configDefinitionsMap.get(configName);
         config = new Config(configName, value);
      }

      return preview;
   }

   private ValidationUtil() {
   }

   public static void validateClusterConfigs(PipelineBean pipelineBean, Configuration dataCollectorConfiguration, RuntimeInfo runtimeInfo, IssueCreator issueCreator, List errors) {
      Preconditions.checkNotNull(dataCollectorConfiguration, "dataCollectorConfiguration must be provided to ValidationUtil constructor when validating cluster configs");
      Preconditions.checkNotNull(runtimeInfo, "runtimeInfo must be provided to ValidationUtil constructor when validating cluster configs");
      PipelineConfigBean config = pipelineBean.getConfig();
      ExecutionMode executionMode = config.executionMode;
      if (EnumSet.of(ExecutionMode.BATCH, ExecutionMode.STREAMING).contains(executionMode)) {
         SparkClusterType clusterType = config.clusterConfig.clusterType;
         if (clusterType != null) {
            switch (clusterType) {
               case YARN:
                  SecurityConfiguration securityConfiguration = new SecurityConfiguration(runtimeInfo, dataCollectorConfiguration);
                  validateYarnClusterConfigs(dataCollectorConfiguration, securityConfiguration, issueCreator, errors, config, runtimeInfo);
                  break;
               case KUBERNETES:
                  errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.clusterType", ValidationError.VALIDATION_0308));
                  break;
               case STANDALONE_SPARK_CLUSTER:
                  validateStandaloneClusterConfigs(issueCreator, errors, config);
            }
         }
      }

   }

   private static void validateYarnClusterConfigs(Configuration dataCollectorConfiguration, SecurityConfiguration securityConfig, IssueCreator issueCreator, List errors, PipelineConfigBean config, RuntimeInfo runtimeInfo) {
      boolean keytabEnabled = config.clusterConfig.useYarnKerberosKeytab;
      boolean keytabAllowed = dataCollectorConfiguration.get("kerberos.pipeline.keytab.allowed", true);
      if (keytabEnabled && !keytabAllowed) {
         errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.useYarnKerberosKeytab", ValidationError.VALIDATION_0401, "kerberos.pipeline.keytab.allowed", keytabAllowed));
      }

      if (keytabEnabled && !runtimeInfo.isEmbedded()) {
         String keytabPathStr = null;
         String errorMsgSuffix = null;
         boolean checkKeytab = true;
         switch (config.clusterConfig.yarnKerberosKeytabSource) {
            case PIPELINE:
               keytabPathStr = config.clusterConfig.yarnKerberosKeytab;
               errorMsgSuffix = "";
               break;
            case PROPERTIES_FILE:
               keytabPathStr = securityConfig.getKerberosKeytab();
               errorMsgSuffix = " via the kerberos.client.keytab configuration property";
               break;
            case PIPELINE_CREDENTIAL_STORE:
               keytabPathStr = "";
               errorMsgSuffix = "";
               checkKeytab = false;
         }

         if (checkKeytab) {
            if (Strings.isNullOrEmpty(keytabPathStr)) {
               errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.yarnKerberosKeytab", ValidationError.VALIDATION_0307, errorMsgSuffix));
            } else {
               Path keytabPath = Paths.get(keytabPathStr);
               if (!keytabPath.isAbsolute()) {
                  errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.yarnKerberosKeytab", ValidationError.VALIDATION_0302, keytabPath.toString(), errorMsgSuffix));
               } else if (!Files.exists(keytabPath, new LinkOption[0])) {
                  errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.yarnKerberosKeytab", ValidationError.VALIDATION_0303, keytabPath.toString(), errorMsgSuffix));
               } else if (!Files.isRegularFile(keytabPath, new LinkOption[0])) {
                  errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.yarnKerberosKeytab", ValidationError.VALIDATION_0304, keytabPath.toString(), errorMsgSuffix));
               }
            }
         }
      }

      boolean alwaysImpersonate = dataCollectorConfiguration.get("hadoop.always.impersonate.current.user", false);
      if (alwaysImpersonate && StringUtils.isNotBlank(config.clusterConfig.hadoopUserName)) {
         errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.hadoopUserName", ValidationError.VALIDATION_0305, "hadoop.always.impersonate.current.user"));
      }

   }

   private static void validateStandaloneClusterConfigs(IssueCreator issueCreator, List errors, PipelineConfigBean config) {
      if (!config.clusterConfig.sparkMasterUrl.startsWith("spark://")) {
         errors.add(issueCreator.create(PipelineGroups.CLUSTER.name(), "clusterConfig.sparkMasterUrl", ValidationError.VALIDATION_0306));
      }

   }

   private static boolean isConnectionVerifierStage(StageDefinition stageDef) {
      return stageDef.getHideStage().contains(com.streamsets.pipeline.api.HideStage.Type.CONNECTION_VERIFIER);
   }

   public static void validateCloudEngineConfigs(PipelineBean pipelineBean, Configuration dataCollectorConfiguration, RuntimeInfo runtimeInfo, IssueCreator issueCreator, List errors) {
      Preconditions.checkNotNull(dataCollectorConfiguration, "dataCollectorConfiguration must be provided to ValidationUtil constructor when validating cloud engine configs");
      Preconditions.checkNotNull(runtimeInfo, "runtimeInfo must be provided to ValidationUtil constructor when validating cloud engine configs");
      PipelineConfigBean config = pipelineBean.getConfig();
      ExecutionMode executionMode = config.executionMode;
      if (executionMode != null) {
         switch (executionMode) {
            case SNOWPARK:
               String[] urlProto = new String[]{"https"};
               if (config.connectionString != null && !config.connectionString.toLowerCase().startsWith("http")) {
                  config.connectionString = "https://" + config.connectionString;
               }

               UrlValidator checkUrl = new SnowflakeURLValidator(urlProto);
               if (config.connectionString == null || !config.connectionString.startsWith("https") || !checkUrl.isValid(config.connectionString)) {
                  errors.add(issueCreator.create("#0", "connectionString", ValidationError.VALIDATION_0500));
               }
         }
      }

   }
}
