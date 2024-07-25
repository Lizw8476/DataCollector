package com.streamsets.datacollector.definition;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.ConfigGroupDefinition;
import com.streamsets.datacollector.config.ExplorerConfigDefinition;
import com.streamsets.datacollector.config.ExplorerDefinition;
import com.streamsets.datacollector.config.ModelType;
import com.streamsets.datacollector.config.PipelineDefinition;
import com.streamsets.datacollector.config.RawSourceDefinition;
import com.streamsets.datacollector.config.ServiceDependencyDefinition;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.creation.PipelineFragmentConfigBean;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.creation.StageConfigBean;
import com.streamsets.datacollector.util.HideConfigsFilter;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.ExplorerConfigDef;
import com.streamsets.pipeline.api.ExplorerStageDef;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.OffsetCommitTrigger;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.ProtoSource;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.StatsAggregatorStage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ExplorerConfigDef.Binding;
import com.streamsets.pipeline.api.ExplorerConfigDef.Location;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.upgrader.SelectorStageUpgrader;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import com.streamsets.systemexplorer.api.ExplorerSchema.None;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.swagger.jaxrs.config.BeanConfig;
import org.apache.commons.lang3.ClassUtils;

public class StageDefinitionExtractor {
   private static final StageDefinitionExtractor EXTRACTOR = new StageDefinitionExtractor();

   public static StageDefinitionExtractor get() {
      return EXTRACTOR;
   }

   static String getStageName(Class klass) {
      return klass.getName().replace(".", "_").replace("$", "_");
   }

   public static List<String> getGroups(Class klass) {
      Set set = new LinkedHashSet();
      addGroupsToList(klass, set);
      List allSuperclasses = ClassUtils.getAllSuperclasses(klass);
      Iterator var3 = allSuperclasses.iterator();

      while(var3.hasNext()) {
         Class superClass = (Class)var3.next();
         if (!superClass.isInterface() && superClass.isAnnotationPresent(ConfigGroups.class)) {
            addGroupsToList(superClass, set);
         }
      }

      if (set.isEmpty()) {
         set.add("");
      }

      return new ArrayList(set);
   }

   private static void addGroupsToList(Class<?> klass, Set<String> set) {
      ConfigGroups groups = (ConfigGroups)klass.getAnnotation(ConfigGroups.class);
      if (groups != null) {
         Class groupKlass = groups.value();
         Enum[] var4 = (Enum[])groupKlass.getEnumConstants();
         int var5 = var4.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            Enum e = var4[var6];
            set.add(e.name());
         }
      }

   }

   public List<ErrorMessage> validate(StageLibraryDefinition libraryDef, Class klass, Object contextMsg) {
      List errors = new ArrayList();
      contextMsg = Utils.formatL("{} Stage='{}'", new Object[]{contextMsg, klass.getSimpleName()});
      StageDef sDef = (StageDef)klass.getAnnotation(StageDef.class);
      if (sDef == null) {
         errors.add(new ErrorMessage(DefinitionError.DEF_300, new Object[]{contextMsg}));
      } else {
         if (!sDef.icon().isEmpty() && klass.getClassLoader().getResource(sDef.icon()) == null) {
            errors.add(new ErrorMessage(DefinitionError.DEF_311, new Object[]{contextMsg, sDef.icon()}));
         }

         StageType type = this.extractStageType(klass);
         if (type == null) {
            errors.add(new ErrorMessage(DefinitionError.DEF_302, new Object[]{contextMsg}));
         }

         boolean errorStage = klass.getAnnotation(ErrorStage.class) != null;
         if (errorStage && type == StageType.SOURCE) {
            errors.add(new ErrorMessage(DefinitionError.DEF_303, new Object[]{contextMsg}));
         }

         if (OffsetCommitter.class.isAssignableFrom(klass) && !Source.class.isAssignableFrom(klass)) {
            errors.add(new ErrorMessage(DefinitionError.DEF_314, new Object[]{contextMsg}));
         }

         if (OffsetCommitTrigger.class.isAssignableFrom(klass) && type != StageType.TARGET) {
            errors.add(new ErrorMessage(DefinitionError.DEF_312, new Object[]{contextMsg}));
         }

         HideConfigs hideConfigs = (HideConfigs)klass.getAnnotation(HideConfigs.class);
         List stageGroups = getGroups(klass);
         List configGroupErrors = ConfigGroupExtractor.get().validate(klass, contextMsg);
         errors.addAll(configGroupErrors);
         errors.addAll(ConfigGroupExtractor.get().validate(klass, contextMsg));
         List configErrors = ConfigDefinitionExtractor.get(klass).validate(klass, stageGroups, contextMsg);
         errors.addAll(configErrors);
         List rawSourceErrors = RawSourceDefinitionExtractor.get().validate(klass, contextMsg);
         errors.addAll(rawSourceErrors);
         if (type != null && rawSourceErrors.isEmpty() && type != StageType.SOURCE && RawSourceDefinitionExtractor.get().extract(klass, contextMsg) != null) {
            errors.add(new ErrorMessage(DefinitionError.DEF_304, new Object[]{contextMsg}));
         }

         if (!sDef.outputStreams().isEnum()) {
            errors.add(new ErrorMessage(DefinitionError.DEF_305, new Object[]{contextMsg, sDef.outputStreams().getSimpleName()}));
         }

         if (type != null && sDef.outputStreams() != StageDef.DefaultOutputStreams.class && type.isOneOf(new StageType[]{StageType.TARGET, StageType.EXECUTOR})) {
            errors.add(new ErrorMessage(DefinitionError.DEF_306, new Object[]{contextMsg}));
         }

         boolean variableOutputStreams = StageDef.VariableOutputStreams.class.isAssignableFrom(sDef.outputStreams());
         List executionModes = ImmutableList.copyOf(sDef.execution());
         if (executionModes.isEmpty()) {
            errors.add(new ErrorMessage(DefinitionError.DEF_307, new Object[]{contextMsg}));
         }

         String outputStreamsDrivenByConfig = sDef.outputStreamsDrivenByConfig();
         if (variableOutputStreams && outputStreamsDrivenByConfig.isEmpty()) {
            errors.add(new ErrorMessage(DefinitionError.DEF_308, new Object[]{contextMsg}));
         }

         if (configErrors.isEmpty() && configGroupErrors.isEmpty()) {
            List configDefs = this.extractConfigDefinitions(libraryDef, klass, hideConfigs, errors, contextMsg);
            ConfigGroupDefinition configGroupDef = ConfigGroupExtractor.get().extract(klass, contextMsg);
            errors.addAll(this.validateConfigGroups(configDefs, configGroupDef, contextMsg));
            if (variableOutputStreams) {
               boolean found = false;
               Iterator var19 = configDefs.iterator();

               while(var19.hasNext()) {
                  ConfigDefinition configDef = (ConfigDefinition)var19.next();
                  if (configDef.getName().equals(outputStreamsDrivenByConfig)) {
                     found = true;
                     break;
                  }
               }

               if (!found) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_309, new Object[]{contextMsg, outputStreamsDrivenByConfig}));
               }
            }
         }
      }

      return errors;
   }

   public StageDefinition extract(StageLibraryDefinition libraryDef, Class klass, Object contextMsg) {
      List errors = this.validate(libraryDef, klass, contextMsg);
      if (errors.isEmpty()) {
         try {
            contextMsg = Utils.formatL("{} Stage='{}'", new Object[]{contextMsg, klass.getSimpleName()});
            StageDef sDef = (StageDef)klass.getAnnotation(StageDef.class);
            String name = getStageName(klass);
            int version = sDef.version();
            String label = sDef.label();
            String description = sDef.description();
            String icon = sDef.icon();
            StageType type = this.extractStageType(klass);
            boolean errorStage = klass.getAnnotation(ErrorStage.class) != null;
            boolean statsAggregatorStage = klass.getAnnotation(StatsAggregatorStage.class) != null;
            boolean pipelineLifecycleStage = klass.getAnnotation(PipelineLifecycleStage.class) != null;
            HideConfigs hideConfigs = (HideConfigs)klass.getAnnotation(HideConfigs.class);
            boolean preconditions = !errorStage && type != StageType.SOURCE && (hideConfigs == null || !hideConfigs.preconditions());
            boolean onRecordError = !errorStage && (hideConfigs == null || !hideConfigs.onErrorRecord());
            HideStage hideStageDef = (HideStage)klass.getAnnotation(HideStage.class);
            boolean connectionVerifierStage = hideStageDef != null && Arrays.stream(hideStageDef.value()).anyMatch((h) -> {
               return h == Type.CONNECTION_VERIFIER;
            });
            List configDefinitions = this.extractConfigDefinitions(libraryDef, klass, hideConfigs, new ArrayList(), contextMsg);
            RawSourceDefinition rawSourceDefinition = RawSourceDefinitionExtractor.get().extract(klass, contextMsg);
            ConfigGroupDefinition configGroupDefinition = ConfigGroupExtractor.get().extract(klass, contextMsg);
            String outputStreamLabelProviderClass = !type.isOneOf(new StageType[]{StageType.TARGET, StageType.EXECUTOR}) ? sDef.outputStreams().getName() : null;
            boolean variableOutputStreams = StageDef.VariableOutputStreams.class.isAssignableFrom(sDef.outputStreams());
            int outputStreams = !variableOutputStreams && !type.isOneOf(new StageType[]{StageType.TARGET, StageType.EXECUTOR}) ? ((Label[])sDef.outputStreams().getEnumConstants()).length : 0;
            int inputStreams = sDef.numberOfInputStreams();
            String inputStreamLabelProviderClass = sDef.inputStreams().getName();
            List executionModes = ImmutableList.copyOf(sDef.execution());
            List executionModesLibraryOverride = libraryDef.getStageExecutionModesOverride(klass);
            if (executionModesLibraryOverride != null) {
               executionModes = executionModesLibraryOverride;
            }

            List libJarsRegex = ImmutableList.copyOf(sDef.libJarsRegex());
            boolean recordsByRef = sDef.recordsByRef();
            boolean bisectable = sDef.bisectable();
            List services = this.extractServiceDependencies(sDef);
            List hideStage = new ArrayList();
            if (hideStageDef != null) {
               hideStage.addAll(Arrays.asList(hideStageDef.value()));
            }

            if (!"Pipeline".equals(libraryDef.getName())) {
               List systemConfigs = ConfigDefinitionExtractor.get(klass).extract(StageConfigBean.class, Collections.emptyList(), "systemConfigs");
               Iterator var36 = systemConfigs.iterator();

               while(var36.hasNext()) {
                  ConfigDefinition def = (ConfigDefinition)var36.next();
                  switch (def.getName()) {
                     case "stageRecordPreconditions":
                     case "stageRequiredFields":
                        if (preconditions) {
                           configDefinitions.add(def);
                        }
                        break;
                     case "stageOnRecordError":
                        if (onRecordError) {
                           configDefinitions.add(def);
                        }
                        break;
                     default:
                        configDefinitions.add(def);
                  }
               }
            }

            Iterator var54 = configDefinitions.iterator();

            while(var54.hasNext()) {
               ConfigDefinition cDef = (ConfigDefinition)var54.next();
               cDef.addAutoELDefinitions(libraryDef);
            }

            boolean privateClassLoader = sDef.privateClassLoader() && System.getProperty(klass.getCanonicalName() + ".no.private.classloader") == null;

            Object upgrader;
            try {
               if (sDef.upgraderDef().isEmpty()) {
                  upgrader = (StageUpgrader)sDef.upgrader().newInstance();
               } else {
                  upgrader = new SelectorStageUpgrader(name, (StageUpgrader)sDef.upgrader().newInstance(), klass.getClassLoader().getResource(sDef.upgraderDef()));
               }
            } catch (Exception var51) {
               throw new IllegalArgumentException(Utils.format("Could not instantiate StageUpgrader for StageDefinition '{}': {}", new Object[]{name, var51.toString()}), var51);
            }

            boolean resetOffset = sDef.resetOffset();
            String onlineHelpRefUrl = sDef.onlineHelpRefUrl();
            boolean offsetCommitController = type == StageType.TARGET && OffsetCommitTrigger.class.isAssignableFrom(klass);
            boolean producesEvents = sDef.producesEvents();
            List eventDefs = ImmutableList.copyOf(sDef.eventDefs());
            String yamlUpgrader = sDef.upgraderDef();
            List tags = ImmutableList.copyOf(sDef.tags());
            ExplorerSchema explorerSchema = None.NONE;

            int var47;
            try {
               ExplorerStageDef[] var45 = sDef.explorers();
               int var46 = var45.length;

               for(var47 = 0; var47 < var46; ++var47) {
                  ExplorerStageDef explorerStageDefinition = var45[var47];
                  explorerSchema = (ExplorerSchema)explorerStageDefinition.schema().getConstructor().newInstance();
               }
            } catch (Exception var52) {
               throw new IllegalArgumentException(Utils.format("Could not instantiate ExplorerSchema for StageDefinition '{}'", new Object[]{sDef.label()}), var52);
            }

            if (!(explorerSchema instanceof ExplorerSchema.None)) {
               this.validateSchemaElementIcons(name, (ExplorerSchema)explorerSchema);
            }

            List explorerDefinitions = new ArrayList();
            ExplorerStageDef[] var61 = sDef.explorers();
            var47 = var61.length;

            for(int var63 = 0; var63 < var47; ++var63) {
               ExplorerStageDef esDef = var61[var63];
               ExplorerDefinition explorerDefinition = new ExplorerDefinition(esDef.type(), (ExplorerSchema)(esDef.schema() == ExplorerSchema.None.class ? None.NONE : (ExplorerSchema)esDef.schema().getConstructor().newInstance()), esDef.loader(), esDef.searcher());
               explorerDefinitions.add(explorerDefinition);
            }

            List compositeConfigDefinitions = ConfigDefinitionExtractor.get(klass).extractComposites(klass, getGroups(klass), configDefinitions, contextMsg);
            return new StageDefinition(sDef, libraryDef, privateClassLoader, klass, name, version, label, description, type, errorStage, preconditions, onRecordError, connectionVerifierStage, configDefinitions, compositeConfigDefinitions, rawSourceDefinition, icon, configGroupDefinition, variableOutputStreams, outputStreams, outputStreamLabelProviderClass, (List)executionModes, recordsByRef, (StageUpgrader)upgrader, libJarsRegex, resetOffset, onlineHelpRefUrl, statsAggregatorStage, pipelineLifecycleStage, offsetCommitController, producesEvents, services, hideStage, sDef.sendsResponse(), sDef.beta(), inputStreams, inputStreamLabelProviderClass, bisectable, eventDefs, yamlUpgrader, tags, (ExplorerSchema)explorerSchema, false, explorerDefinitions, sDef.dynamicLabel());
         } catch (Exception var53) {
            throw new IllegalStateException("Exception while extracting stage definition for " + getStageName(klass), var53);
         }
      } else {
         throw new IllegalArgumentException(Utils.format("Invalid StageDefinition: {}", new Object[]{errors}));
      }
   }

   private Optional validateSchemaElementIcon(ClassLoader schemaClassLoader, String icon, String contextMsg) {
      return !icon.isEmpty() && schemaClassLoader.getResource(icon) == null ? Optional.of(new ErrorMessage(DefinitionError.DEF_311, new Object[]{contextMsg, icon})) : Optional.empty();
   }

   private Optional validateSchemaElementIcon(ClassLoader schemaClassLoader, ExplorerSchema.Element element, String contextMsg) {
      return !element.getIcon().isEmpty() && schemaClassLoader.getResource(element.getIcon()) == null ? Optional.of(new ErrorMessage(DefinitionError.DEF_311, new Object[]{contextMsg, element.getIcon()})) : Optional.empty();
   }

   private List validateSchemaElementIcons(ClassLoader classLoader, List schemaElements, String contextMsg, List errors) {
      Iterator var5 = schemaElements.iterator();

      while(var5.hasNext()) {
         ExplorerSchema.Element element = (ExplorerSchema.Element)var5.next();
         Optional var10000 = element.asAtom().flatMap((a) -> {
            return this.validateSchemaElementIcon(classLoader, (ExplorerSchema.Element)a, contextMsg);
         });
         Objects.requireNonNull(errors);
         var10000.ifPresent(errors::add);
         var10000 = element.asSet().flatMap((a) -> {
            return this.validateSchemaElementIcon(classLoader, (ExplorerSchema.Element)a, contextMsg);
         });
         Objects.requireNonNull(errors);
         var10000.ifPresent(errors::add);
      }

      return errors;
   }

   private void validateSchemaElementIcons(String stageName, ExplorerSchema schema) {
      List errors = this.validateSchemaElementIcons(schema.getClass().getClassLoader(), schema.getRoot().getElements(), Utils.format("StageDefinition '{}' Explorer schema: {}", new Object[]{stageName, schema.getClass().getSimpleName(), new ArrayList()}), new ArrayList());
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(errors.toString());
      }
   }

   static void resolveExplorers(Class klass, List<ConfigDefinition> configDefs, Map existingDriverExplorers, Map<String, List<ConfigDefinition>> configsForAdditionalResolution) {
      StageDef sDef = (StageDef)klass.getAnnotation(StageDef.class);
      Map schemas = (Map)Arrays.stream(sDef.explorers()).collect(Collectors.toMap((e) -> {
         return e.type();
      }, (e) -> {
         if (e.schema() == ExplorerSchema.None.class) {
            return None.NONE;
         } else {
            try {
               return (ExplorerSchema)e.schema().getConstructor().newInstance();
            } catch (Exception var2) {
               throw new RuntimeException("Failed to create an instance of schema [" + e.schema() + "]", var2);
            }
         }
      }));
      if (!schemas.isEmpty()) {
         List<ConfigDefinition> explorerConfigs = (List)configDefs.stream().filter((def) -> {
            return def._getExplorerConfigDef() != null;
         }).filter((def) -> {
            String explorerInstanceId = def._getExplorerConfigDef().explorerType();
            if (schemas.keySet().contains(explorerInstanceId)) {
               return true;
            } else {
               throw new RuntimeException(String.format("Explorer [%s] not found", explorerInstanceId));
            }
         }).collect(Collectors.toList());
         List configsForDrivenResolution = new ArrayList(explorerConfigs);
         Map<String, List<ConfigDefinition>> configsForAdditionalResolution_ = (Map)explorerConfigs.stream().collect(Collectors.toMap((e) -> {
            return e.getName();
         }, (e) -> {
            return e;
         }));
         configsForAdditionalResolution_.putAll(configsForAdditionalResolution.entrySet().stream().collect(Collectors.toMap((e) -> {
            return ((String)e.getKey()).startsWith("P^") ? (String)e.getKey() : "^" + (String)e.getKey();
         }, Map.Entry::getValue)));
         Map<String, List<ConfigDefinition>> explorerIdToConfigDefsMap = (Map)explorerConfigs.stream().collect(Collectors.groupingBy((c) -> {
            return c._getExplorerConfigDef().explorerId();
         }));
         explorerIdToConfigDefsMap.forEach((explorerId, configs) -> {
            ConfigDefinition driverConfig = (ConfigDefinition)existingDriverExplorers.get(explorerId);
            if (driverConfig == null) {
               driverConfig = resolveDriverConfig(klass, schemas, configsForAdditionalResolution_, explorerId, configs);
            } else if (!filterByExplorerBinding(configs, Binding.DRIVER, true).isEmpty()) {
               throw new RuntimeException("There is more than one explorer driver config with the same explorer ID");
            }

            if (driverConfig == null) {
               throw new RuntimeException("There is no driver for explorer ID");
            } else {
               resolveDrivenConfigs(klass, schemas, explorerId, configsForDrivenResolution, configsForAdditionalResolution_, driverConfig, configs);
            }
         });
         resolveExplorerPositionAt(klass, explorerConfigs, configsForAdditionalResolution_);
      }

   }

   static void resolveExplorerPositionAt(Class stageClass, List<ConfigDefinition> configs, Map<String, List<ConfigDefinition>> configsForAdditionalResolution) {
      Set configNames = (Set)configs.stream().map(ConfigDefinition::getName).collect(Collectors.toSet());
      Map configMap = (Map)configs.stream().collect(Collectors.toMap(ConfigDefinition::getName, (c) -> {
         return c;
      }));
      Map explorerDriverConfigMap = (Map)configsForAdditionalResolution.entrySet().stream().filter((e) -> {
         return ((ConfigDefinition)e.getValue())._getExplorerConfigDef() != null;
      }).filter((e) -> {
         return ((ConfigDefinition)e.getValue())._getExplorerConfigDef().binding() == Binding.DRIVER;
      }).collect(Collectors.toMap((e) -> {
         return ((ConfigDefinition)e.getValue()).getExplorerConfig().getId();
      }, (e) -> {
         return (ConfigDefinition)e.getValue();
      }));
      filterByExplorerBinding(configs, Binding.DRIVER, true).stream().forEach((config) -> {
         String configName = config.getName();
         String configNamePrefix = configName.lastIndexOf(".") == -1 ? "" : configName.substring(0, configName.lastIndexOf(".") + 1);
         ExplorerConfigDefinition explorerConfig = config.getExplorerConfig();
         Map driverPositionAt = explorerConfig.getSetConfigsWith().entrySet().stream().collect(Collectors.toMap(Map.Entry::getValue, (e) -> {
            List list = new ArrayList();
            list.add((String)e.getKey());
            return list;
         }));
         String[] var10 = config._getExplorerConfigDef().additionalPositionAt();
         int var11 = var10.length;

         for(int var12 = 0; var12 < var11; ++var12) {
            String additionalPositionAt = var10[var12];
            String additionalPositionAtResolvedName = ConfigDefinitionExtractor.resolveConfig(configNamePrefix, configNames, additionalPositionAt, String.format("Stage %s, config %s", stageClass, configName));
            ConfigDefinition additionalPositionAtConfig = (ConfigDefinition)configMap.get(additionalPositionAtResolvedName);
            if (additionalPositionAtConfig == null) {
               additionalPositionAtConfig = (ConfigDefinition)configsForAdditionalResolution.get(additionalPositionAtResolvedName);
               if (additionalPositionAtConfig == null) {
                  throw new RuntimeException(String.format("Stage %s, config %s, DRIVER config has a positionAt %s config which it does not exists", stageClass, config.getName(), additionalPositionAt));
               }
            }

            ExplorerConfigDef positionAtExplorerConfig = additionalPositionAtConfig._getExplorerConfigDef();
            if (positionAtExplorerConfig == null) {
               throw new RuntimeException(String.format("Stage %s, config %s, DRIVER config has a positionAt %s config which does not have explorer configuration", stageClass, config.getName(), additionalPositionAt));
            }

            String schemaElement = positionAtExplorerConfig.schemaElement();
            ((List)driverPositionAt.computeIfAbsent(schemaElement, (k) -> {
               return new ArrayList();
            })).add(additionalPositionAtResolvedName);
         }

         explorerConfig.setPositionAt(driverPositionAt);
         explorerDriverConfigMap.put(explorerConfig.getId(), config);
      });
      filterByExplorerBinding(configs, Binding.DRIVEN, true).stream().forEach((config) -> {
         String configName = config.getName();
         String configNamePrefix = configName.lastIndexOf(".") == -1 ? "" : configName.substring(0, configName.lastIndexOf(".") + 1);
         ExplorerConfigDefinition explorerConfig = config.getExplorerConfig();
         ConfigDefinition driverConfig = (ConfigDefinition)explorerDriverConfigMap.get(explorerConfig.getId());
         Map drivenPositionAt = new HashMap();
         ((List)drivenPositionAt.computeIfAbsent(driverConfig.getExplorerConfig().getSchemaElement(), (k) -> {
            return new ArrayList();
         })).add(driverConfig.getName());
         driverConfig.getExplorerConfig().getPositionAt().forEach((key, value) -> {
            ((List)drivenPositionAt.computeIfAbsent(key, (k) -> {
               return new ArrayList();
            })).addAll(value);
         });
         String[] var11 = config._getExplorerConfigDef().additionalPositionAt();
         int var12 = var11.length;

         for(int var13 = 0; var13 < var12; ++var13) {
            String additionalPositionAt = var11[var13];
            String additionalPositionAtResolvedName = ConfigDefinitionExtractor.resolveConfig(configNamePrefix, configNames, additionalPositionAt, String.format("Stage %s, config %s", stageClass, configName));
            ConfigDefinition additionalPositionAtConfig = (ConfigDefinition)configMap.get(additionalPositionAtResolvedName);
            if (additionalPositionAtConfig == null) {
               additionalPositionAtConfig = (ConfigDefinition)configsForAdditionalResolution.get(additionalPositionAtResolvedName);
               if (additionalPositionAtConfig == null) {
                  throw new RuntimeException(String.format("Stage %s, config %s, DRIVEN config has a positionAt %s config which it does not exists", stageClass, config.getName(), additionalPositionAt));
               }
            }

            ExplorerConfigDef positionAtExplorerConfig = additionalPositionAtConfig._getExplorerConfigDef();
            if (positionAtExplorerConfig == null) {
               throw new RuntimeException(String.format("Stage %s, config %s, DRIVEN config has a positionAt %s config which does not have explorer configuration", stageClass, config.getName(), additionalPositionAt));
            }

            String schemaElement = positionAtExplorerConfig.schemaElement();
            ((List)drivenPositionAt.computeIfAbsent(schemaElement, (k) -> {
               return new ArrayList();
            })).add(additionalPositionAtResolvedName);
         }

         explorerConfig.setPositionAt(drivenPositionAt);
      });
   }

   static List<ConfigDefinition> filterByExplorerBinding(List<ConfigDefinition> configs, ExplorerConfigDef.Binding binding, boolean matching) {
      Function<ConfigDefinition, Boolean> predicate = (c) -> {
         boolean var10000;
         label25: {
            if (c._getExplorerConfigDef() != null) {
               if (matching) {
                  if (c._getExplorerConfigDef().binding() == binding) {
                     break label25;
                  }
               } else if (c._getExplorerConfigDef().binding() != binding) {
                  break label25;
               }
            }

            var10000 = false;
            return var10000;
         }

         var10000 = true;
         return var10000;
      };
      Objects.requireNonNull(predicate);
      return configs.stream().filter(predicate::apply).collect(Collectors.toList());
   }

   static ConfigDefinition resolveDriverConfig(Class stageKlass, Map schemas, Map configsForAdditionalResolution, String explorerId, List<ConfigDefinition> configs) {
      List driverConfigs = filterByExplorerBinding(configs, Binding.DRIVER, true);
      if (driverConfigs.isEmpty()) {
         throw new RuntimeException(String.format("Stage %s, there is no driver for explorer %s", stageKlass, explorerId));
      } else if (driverConfigs.size() > 1) {
         throw new RuntimeException(String.format("Stage %s, there is more than one driver for the same explorer %s", stageKlass, explorerId));
      } else {
         ConfigDefinition driverConfig = (ConfigDefinition)driverConfigs.get(0);
         String driverConfigName = driverConfig.getName();
         String driverConfigNamePrefix = driverConfigName.lastIndexOf(".") == -1 ? "" : driverConfigName.substring(0, driverConfigName.lastIndexOf(".") + 1);
         ExplorerConfigDef explorerConfigDef = driverConfig._getExplorerConfigDef();
         String driverSchemaElement = explorerConfigDef.schemaElement();
         List<ConfigDefinition> driverParentConfigs = filterByExplorerBinding(configs, Binding.DRIVER_PARENT, true);
         Set<String> configNames = (Set)configs.stream().map(ConfigDefinition::getName).collect(Collectors.toSet());
         Map<String, List<String>> schemaBindingsForSearch = new HashMap();
         Arrays.stream(driverConfig._getExplorerConfigDef().additionalDrivenBindings()).forEach((configName) -> {
            configName = ConfigDefinitionExtractor.resolveConfig(driverConfigNamePrefix, configNames, configName, "CONTEXT");
            ConfigDefinition configDefBinding = (ConfigDefinition)configsForAdditionalResolution.get(configName);
            if (configDefBinding == null) {
               throw new RuntimeException(String.format("Stage %s, DRIVER config %s has an additional binding config %s that does not exists", stageKlass, driverConfig.getName(), configName));
            } else {
               ExplorerConfigDef def = configDefBinding._getExplorerConfigDef();
               if (def == null) {
                  throw new RuntimeException(String.format("Stage %s, DRIVER config %s has an additional binding config %s that does not have explorer config", stageKlass, driverConfig.getName(), configName));
               } else if (explorerId.equals(def.explorerId())) {
                  throw new RuntimeException(String.format("Stage %s, DRIVER config %s additional binding config %s cannot have same explorer ID as driver config", stageKlass, driverConfig.getName(), configName));
               } else if (!((ExplorerSchema)schemas.get(def.explorerType())).getElementNames().contains(def.schemaElement())) {
                  throw new RuntimeException(String.format("Stage %s, DRIVER config %s additional binding config %s has an invalid schema element", stageKlass, driverConfig.getName(), configName));
               } else {
                  ((List)schemaBindingsForSearch.computeIfAbsent(def.schemaElement(), (k) -> {
                     return new ArrayList();
                  })).add(configName);
               }
            }
         });
         List<ConfigDefinition> invalidBindings = driverParentConfigs.stream().filter((c) -> {
            return c._getExplorerConfigDef().additionalDrivenBindings().length > 0;
         }).collect(Collectors.toList());
         if (!invalidBindings.isEmpty()) {
            throw new RuntimeException(String.format("Stage %s, DRIVER config %s invalid additional bindings %s", stageKlass, driverConfig.getName(), invalidBindings));
         } else if (!((ExplorerSchema)schemas.get(explorerConfigDef.explorerType())).getElementNames().contains(driverSchemaElement)) {
            throw new RuntimeException(String.format("Stage %s, DRIVER config %s has an invalid schema element %s", stageKlass, driverConfig.getName(), driverSchemaElement));
         } else {
            Set<String> schemaNamesInConfigs = driverParentConfigs.stream().map((c) -> {
               return c._getExplorerConfigDef();
            }).map((d) -> {
               if (!((ExplorerSchema)schemas.get(d.explorerType())).getElementNames().contains(d.schemaElement())) {
                  throw new RuntimeException(String.format("Stage %s, DRIVER_PARENT config %s has a invalid schema element %s", stageKlass, driverConfig.getName(), d.schemaElement()));
               } else {
                  return d.schemaElement();
               }
            }).collect(Collectors.toSet());
            List<String> driverParents = ((ExplorerSchema)schemas.get(explorerConfigDef.explorerType())).getParents(driverSchemaElement);
            Map<String, String> bindings = driverParentConfigs.stream().collect(Collectors.toMap(ConfigDefinition::getName, (e) -> {
               return e._getExplorerConfigDef().schemaElement();
            }));
            if (!driverParents.containsAll(bindings.values())) {
               bindings.keySet().removeAll(driverParents);
               throw new RuntimeException(String.format("Stage %s, DRIVER_PARENT config %s chain to root is not complete, missing %s", stageKlass, driverConfig.getName(), bindings));
            } else if (!explorerConfigDef.location().equals(Location.PROPERTY) && !explorerConfigDef.location().equals(Location.LIST_MULTI_VALUE)) {
               throw new RuntimeException(String.format("Stage %s, DRIVER_PARENT config %s must have PROPERTY as location", stageKlass, driverConfig.getName()));
            } else {
               ExplorerConfigDefinition explorerConfigDefinition = new ExplorerConfigDefinition(explorerId,
                       explorerConfigDef.label().trim().isEmpty() ? driverConfig.getLabel() : explorerConfigDef.label(),
                       explorerConfigDef.description().trim().isEmpty() ? driverConfig.getDescription() : explorerConfigDef.description(),
                       explorerConfigDef.explorerType(), explorerConfigDef.nextExplorer().trim().isEmpty() ? null : explorerConfigDef.nextExplorer(),
                       Binding.DRIVER, bindings, schemaBindingsForSearch, driverSchemaElement, explorerConfigDef.location(),
                       explorerConfigDef.upTruncateResult(), explorerConfigDef.additionalDepth(),
                       Arrays.asList(explorerConfigDef.configSchemaAttributes()),
                       Arrays.asList(explorerConfigDef.explorerSchemaAttributes()));
               driverConfig.setExplorerConfig(explorerConfigDefinition);
               return driverConfig;
            }
         }
      }
   }

   static void resolveDrivenConfigs(Class stageClass, Map schemas, String explorerId, List allExplorersConfigs, Map configsForAdditionalResolution, ConfigDefinition driverConfig, List explorerConfigsToResolve) {
      Map allExplorersConfigMap = (Map)allExplorersConfigs.stream().collect(Collectors.toMap(ConfigDefinition::getName, (c) -> {
         return c;
      }));
      Map<String, List<String>> baseSchemaBindings = driverConfig.getExplorerConfig().getSetConfigsWith().entrySet().stream().collect(Collectors.toMap(Map.Entry::getValue, (e) -> {
         return Arrays.asList((String)e.getKey());
      }));
      ((List)baseSchemaBindings.computeIfAbsent(driverConfig.getExplorerConfig().getSchemaElement(), (k) -> {
         return new ArrayList();
      })).add(driverConfig.getName());
      filterByExplorerBinding(explorerConfigsToResolve, Binding.DRIVEN, true).forEach((eCD) -> {
         ConfigDefinition drivenConfig = (ConfigDefinition)eCD;
         Map schemaBindingsForSearch = (Map)baseSchemaBindings.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, (e) -> {
            return new ArrayList((Collection)e.getValue());
         }));
         ExplorerConfigDef drivenConfigDef = drivenConfig._getExplorerConfigDef();
         if (!((ExplorerSchema)schemas.get(drivenConfigDef.explorerType())).getElementNames().contains(drivenConfigDef.schemaElement())) {
            throw new RuntimeException(String.format("Stage %s, config %s, DRIVEN config has an invalid schema element %s", stageClass, drivenConfig.getName(), drivenConfigDef.schemaElement()));
         } else {
            Arrays.stream(drivenConfigDef.additionalDrivenBindings()).forEach((configName) -> {
               ConfigDefinition configDefBinding = (ConfigDefinition)allExplorersConfigMap.get(configName);
               if (configDefBinding == null) {
                  configDefBinding = (ConfigDefinition)configsForAdditionalResolution.get(configName);
               }

               if (configDefBinding == null) {
                  throw new RuntimeException(String.format("Stage %s, config %s, DRIVEN config has an additional binding %s config which it does not exists or it does not have explorer config", stageClass, drivenConfig.getName(), configName));
               } else {
                  ExplorerConfigDef def = configDefBinding._getExplorerConfigDef();
                  if (def == null) {
                     throw new RuntimeException(String.format("Stage %s, config %s, DRIVEN config %s does not have explorer configuration", stageClass, drivenConfig.getName(), configName));
                  } else if (!((ExplorerSchema)schemas.get(def.explorerType())).getElementNames().contains(def.schemaElement())) {
                     throw new RuntimeException(String.format("Stage %s, config %s, DRIVER additional binding config has an invalid schema element %s", stageClass, drivenConfig.getName(), def.schemaElement()));
                  } else {
                     ((List)schemaBindingsForSearch.computeIfAbsent(def.schemaElement(), (k) -> {
                        return new ArrayList();
                     })).add(configName);
                  }
               }
            });
            ExplorerConfigDefinition explorerConfigDefinition = new ExplorerConfigDefinition(explorerId, drivenConfigDef.label().trim().isEmpty() ? drivenConfig.getLabel() : drivenConfigDef.label(),
                    drivenConfigDef.description().trim().isEmpty() ? drivenConfig.getDescription() : drivenConfigDef.description(),
                    drivenConfigDef.explorerType(), drivenConfigDef.nextExplorer().trim().isEmpty() ? null : drivenConfigDef.nextExplorer(),
                    Binding.DRIVEN, Collections.emptyMap(), schemaBindingsForSearch,
                    drivenConfigDef.schemaElement(), drivenConfigDef.location(), drivenConfigDef.upTruncateResult(),
                    drivenConfigDef.additionalDepth(), Arrays.asList(drivenConfigDef.configSchemaAttributes()),
                    Arrays.asList(drivenConfigDef.explorerSchemaAttributes()));
            drivenConfig.setExplorerConfig(explorerConfigDefinition);
         }
      });
   }

   static void resolveExplorersInListBeans(Class klass, List explorerStageConfigs, List<List<ConfigDefinition>> cDefsListBeans, Map configsForAdditionalBindingResolution) {
      List<ConfigDefinition> driverConfigs = filterByExplorerBinding(explorerStageConfigs, Binding.DRIVER, true);
      Map explorerDriverConfigMap = (Map)driverConfigs.stream().collect(Collectors.toMap((c) -> {
         return c.getExplorerConfig().getId();
      }, (c) -> {
         return c;
      }));
      Map explorerStageConfigMap = (Map)explorerStageConfigs.stream().collect(Collectors.toMap(ConfigDefinition::getName, (c) -> {
         return c;
      }));
      explorerStageConfigMap.putAll(configsForAdditionalBindingResolution);
      cDefsListBeans.forEach((listBeanConfig) -> {
         resolveExplorers(klass, listBeanConfig, explorerDriverConfigMap, explorerStageConfigMap);
      });
   }

   static List getListBeanConfigs(List<ConfigDefinition> cDefs, boolean getTopLevelNonListBean) {
      List list = new ArrayList();
      if (getTopLevelNonListBean) {
         list.add(cDefs.stream().filter((cDef) -> {
            return cDef.getModel() == null || cDef.getModel().getModelType() != ModelType.LIST_BEAN;
         }).collect(Collectors.toList()));
      }

      cDefs.stream().filter((cDef) -> {
         return cDef.getModel() != null && cDef.getModel().getModelType() == ModelType.LIST_BEAN;
      }).map((listBeanConfig) -> {
         return getListBeanConfigs(listBeanConfig.getModel().getConfigDefinitions(), true);
      }).forEach((l) -> {
         list.addAll(l);
      });
      return list;
   }

   static void resolveExplorers(Class klass, Map configsForAdditionalBindingResolution, List<ConfigDefinition> configs) {
      resolveExplorers(klass, configs, Collections.emptyMap(), configsForAdditionalBindingResolution);
      List cDefsListBeans = getListBeanConfigs(configs, false);
      resolveExplorersInListBeans(klass, configs, cDefsListBeans, configsForAdditionalBindingResolution);
   }

   public static void resolveExplorers(Class klass, List configs) {
      resolveExplorers(klass, Collections.emptyMap(), configs);
   }

   Map<String, ConfigDefinition> getPipelineExplorerConfigs() {
      return PipelineDefinition.getExplorerConfigs();
   }

   private List<ConfigDefinition> extractConfigDefinitions(StageLibraryDefinition libraryDef, Class klass, HideConfigs hideConfigs,
                                                           List errors, Object contextMsg) {
      List<String> stageGroups = getGroups(klass);
      List<ConfigDefinition> configs = ConfigDefinitionExtractor.get(klass).extract(klass, stageGroups, contextMsg);
      Map<String, ConfigDefinition> configsForAdditionalBindingResolution = klass == PipelineConfigBean.class ? Collections.emptyMap() : this.getPipelineExplorerConfigs();
      resolveExplorers(klass, configsForAdditionalBindingResolution, configs);
      HideConfigsFilter hideConfigsFilter = new HideConfigsFilter();
      hideConfigsFilter.filter(klass, configs, hideConfigs);
      if (!hideConfigsFilter.getRemainingHideConfigNames().isEmpty()) {
         Iterator var10 = hideConfigsFilter.getRemainingHideConfigNames().iterator();

         while(var10.hasNext()) {
            String hideConfig = (String)var10.next();
            errors.add(new ErrorMessage(DefinitionError.DEF_313, new Object[]{contextMsg, hideConfig}));
         }
      }

      return hideConfigsFilter.getFilteredConfigs();
   }

   private StageType extractStageType(Class klass) {
      StageType type;
      if (ProtoSource.class.isAssignableFrom(klass)) {
         type = StageType.SOURCE;
      } else if (Processor.class.isAssignableFrom(klass)) {
         type = StageType.PROCESSOR;
      } else if (Executor.class.isAssignableFrom(klass)) {
         type = StageType.EXECUTOR;
      } else if (Target.class.isAssignableFrom(klass)) {
         type = StageType.TARGET;
      } else if (!PipelineConfigBean.class.isAssignableFrom(klass) && !PipelineFragmentConfigBean.class.isAssignableFrom(klass) && !RuleDefinitionsConfigBean.class.isAssignableFrom(klass)) {
         type = null;
      } else {
         type = StageType.PIPELINE;
      }

      return type;
   }

   private List<ServiceDependencyDefinition> extractServiceDependencies(StageDef stageDef) {
      List services = new LinkedList();
      ServiceDependency[] var3 = stageDef.services();
      int var4 = var3.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         ServiceDependency dependency = var3[var5];
         Map configuration = new HashMap();
         ServiceConfiguration[] var8 = dependency.configuration();
         int var9 = var8.length;

         for(int var10 = 0; var10 < var9; ++var10) {
            ServiceConfiguration conf = var8[var10];
            configuration.put(conf.name(), conf.value());
         }

         services.add(new ServiceDependencyDefinition(dependency.service(), configuration));
      }

      return services;
   }

   private List<ErrorMessage> validateConfigGroups(List configs, ConfigGroupDefinition groups, Object contextMsg) {
      List errors = new ArrayList();
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         ConfigDefinition config = (ConfigDefinition)var5.next();
         if (!config.getGroup().isEmpty() && !groups.getGroupNames().contains(config.getGroup())) {
            errors.add(new ErrorMessage(DefinitionError.DEF_310, new Object[]{contextMsg, config.getName(), config.getGroup()}));
         }
      }

      return errors;
   }
}
