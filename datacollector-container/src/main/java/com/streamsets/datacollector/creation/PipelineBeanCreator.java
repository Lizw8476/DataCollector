package com.streamsets.datacollector.creation;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.*;
import com.streamsets.datacollector.definition.StageDefinitionExtractor;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.stagelibrary.ClassLoaderReleaser;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.Interceptor;
import com.streamsets.pipeline.api.interceptor.InterceptorCreator;
import com.streamsets.pipeline.api.interceptor.InterceptorCreator.InterceptorType;
import com.streamsets.pipeline.api.service.Service;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class PipelineBeanCreator {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineBeanCreator.class);
   public static final String PIPELINE_LIB_DEFINITION = "Pipeline";
   public static final String FRAGMENT_LIB_DEFINITION = "Fragment";
   private static final String RULE_DEFINITIONS_LIB_DEFINITION = "RuleDefinitions";
   private static final String PARAMETERS = "constants";
   private static final PipelineBeanCreator CREATOR = new PipelineBeanCreator() {
   };
   public static final StageDefinition PIPELINE_DEFINITION = getPipelineDefinition();
   public static final StageDefinition RULES_DEFINITION = getRulesDefinition();
   public static final StageDefinition FRAGMENT_DEFINITION = getFragmentDefinition();

   public static PipelineBeanCreator get() {
      return CREATOR;
   }

   public static void prepareForConnections(Configuration configuration, RuntimeInfo runtimeInfo) {
      ConfigInjector.prepareForConnections(configuration, runtimeInfo);
   }

   private static StageDefinition getPipelineDefinition() {
      StageLibraryDefinition libraryDef = new StageLibraryDefinition(Thread.currentThread().getContextClassLoader(), "Pipeline", "Pipeline", new Properties(), (Class[])null, null, null);
      return StageDefinitionExtractor.get().extract(libraryDef, PipelineConfigBean.class, "Pipeline Config Definitions");
   }

   private static StageDefinition getRulesDefinition() {
      StageLibraryDefinition libraryDef = new StageLibraryDefinition(Thread.currentThread().getContextClassLoader(), "RuleDefinitions", "RuleDefinitions", new Properties(), (Class[])null, null, null);
      return StageDefinitionExtractor.get().extract(libraryDef, RuleDefinitionsConfigBean.class, "Rules Definitions Config Definitions");
   }

   private static StageDefinition getFragmentDefinition() {
      StageLibraryDefinition libraryDef = new StageLibraryDefinition(Thread.currentThread().getContextClassLoader(), "Fragment", "Fragment", new Properties(), (Class[])null, null, null);
      return StageDefinitionExtractor.get().extract(libraryDef, PipelineFragmentConfigBean.class, "Fragment Config Definitions");
   }

   public PipelineFragmentConfigBean createFragment(
           PipelineFragmentConfiguration pipelineConf,
           List<Issue> errors,
           Map<String, Object> runtimeParameters,
           String user,
           Map<String, ConnectionConfiguration> connections) {
      int priorErrors = errors.size();
      PipelineFragmentConfigBean fragmentConfigBean = this.createFragmentConfigs(pipelineConf, errors, runtimeParameters, user, connections);
      return errors.size() == priorErrors ? fragmentConfigBean : null;
   }

   public PipelineConfigBean create(
           PipelineConfiguration pipelineConf,
           List<Issue> errors,
           Map<String, Object> runtimeParameters,
           String user,
           Map<String, ConnectionConfiguration> connections
   ) {
      int priorErrors = errors.size();
      PipelineConfigBean pipelineConfigBean = this.createPipelineConfigs(pipelineConf, errors, runtimeParameters, user, connections);
      return errors.size() == priorErrors ? pipelineConfigBean : null;
   }

   public RuleDefinitionsConfigBean createRuleDefinitionsConfigBean(RuleDefinitions ruleDefinitions, List errors, Map runtimeParameters) {
      RuleDefinitionsConfigBean ruleDefinitionsConfigBean = new RuleDefinitionsConfigBean();
      ConfigInjector.get().injectStage(ruleDefinitionsConfigBean, RULES_DEFINITION, getRulesConfAsStageConf(ruleDefinitions), runtimeParameters, null, null, errors);
      return ruleDefinitionsConfigBean;
   }

   public PipelineBean create(
           boolean forExecution,
           StageLibraryTask library,
           PipelineConfiguration pipelineConf,
           InterceptorCreatorContextBuilder interceptorContextBuilder,
           String user,
           Map<String, ConnectionConfiguration> connections,
           List<Issue> errors
   ) {
      return create(forExecution, library, pipelineConf, interceptorContextBuilder, errors, null, user, connections);
   }

   public PipelineBean create(
           boolean forExecution,
           StageLibraryTask library,
           PipelineConfiguration pipelineConf,
           InterceptorCreatorContextBuilder interceptorContextBuilder,
           List<Issue> errors,
           Map<String, Object> runtimeParameters,
           String user,
           Map<String, ConnectionConfiguration> connections
   ) {
      int priorErrors = errors.size();
      PipelineConfigBean pipelineConfigBean = this.create(pipelineConf, errors, runtimeParameters, user, connections);
      StageBean errorStageBean = null;
      StageBean statsStageBean = null;
      StageBean origin = null;
      PipelineStageBeans stages = null;
      PipelineStageBeans startEventBeans = null;
      PipelineStageBeans stopEventBeans = null;
      if (pipelineConfigBean != null && pipelineConfigBean.constants != null) {
         Map resolvedConstants = pipelineConfigBean.constants;
         if (interceptorContextBuilder != null) {
            interceptorContextBuilder.withExecutionMode(pipelineConfigBean.executionMode).withDeliveryGuarantee(pipelineConfigBean.deliveryGuarantee);
         }

         if (!pipelineConf.getStages().isEmpty()) {
            origin = this.createStageBean(forExecution, library, (StageConfiguration)pipelineConf.getStages().get(0), true, false, false, resolvedConstants, interceptorContextBuilder, user, connections, errors);
            stages = this.createPipelineStageBeans(forExecution, library, pipelineConf.getStages().subList(1, pipelineConf.getStages().size()), interceptorContextBuilder, resolvedConstants, user, connections, errors);
         }

         StageConfiguration statsStageConf = pipelineConf.getStatsAggregatorStage();
         if (statsStageConf != null) {
            statsStageBean = this.createStageBean(forExecution, library, statsStageConf, true, false, false, resolvedConstants, interceptorContextBuilder, user, connections, errors);
         }

         StageConfiguration errorStageConf = pipelineConf.getErrorStage();
         if (errorStageConf != null) {
            errorStageBean = this.createStageBean(forExecution, library, errorStageConf, true, true, false, resolvedConstants, interceptorContextBuilder, user, connections, errors);
         } else if (!pipelineConfigBean.executionMode.equals(ExecutionMode.BATCH) && !pipelineConfigBean.executionMode.equals(ExecutionMode.STREAMING) && !pipelineConfigBean.executionMode.equals(ExecutionMode.SNOWPARK)) {
            errors.add(IssueCreator.getPipeline().create(PipelineGroups.BAD_RECORDS.name(), "badRecordsHandling", CreationError.CREATION_009));
         }

         StageBean startBean = null;
         if (CollectionUtils.isNotEmpty(pipelineConf.getStartEventStages())) {
            startBean = this.createStageBean(forExecution, library, (StageConfiguration)pipelineConf.getStartEventStages().get(0), true, false, true, resolvedConstants, interceptorContextBuilder, user, connections, errors);
         }

         startEventBeans = new PipelineStageBeans((List)(startBean == null ? Collections.emptyList() : ImmutableList.of(startBean)));
         StageBean stopBean = null;
         if (CollectionUtils.isNotEmpty(pipelineConf.getStopEventStages())) {
            stopBean = this.createStageBean(forExecution, library, (StageConfiguration)pipelineConf.getStopEventStages().get(0), true, false, true, resolvedConstants, interceptorContextBuilder, user, connections, errors);
         }

         stopEventBeans = new PipelineStageBeans((List)(stopBean == null ? Collections.emptyList() : ImmutableList.of(stopBean)));
         if (pipelineConfigBean.webhookConfigs != null && !pipelineConfigBean.webhookConfigs.isEmpty()) {
            int index = 0;

            for(Iterator var23 = pipelineConfigBean.webhookConfigs.iterator(); var23.hasNext(); ++index) {
               PipelineWebhookConfig webhookConfig = (PipelineWebhookConfig)var23.next();
               if (StringUtils.isEmpty(webhookConfig.webhookUrl)) {
                  Issue issue = IssueCreator.getPipeline().create(PipelineGroups.NOTIFICATIONS.name(), "webhookUrl", CreationError.CREATION_080);
                  issue.setAdditionalInfo("index", index);
                  errors.add(issue);
                  break;
               }
            }
         }
      }

      return errors.size() != priorErrors ? null : new PipelineBean(pipelineConfigBean, origin, stages, errorStageBean, statsStageBean, startEventBeans, stopEventBeans);
   }

   private PipelineStageBeans createPipelineStageBeans(
           boolean forExecution,
           StageLibraryTask library,
           List<StageConfiguration> stageConfigurations,
           InterceptorCreatorContextBuilder interceptorContextBuilder,
           Map<String, Object> constants,
           String user,
           Map<String, ConnectionConfiguration> connections,
           List<Issue> errors
   ) {
      List<StageBean> stageBeans = new ArrayList<>(stageConfigurations.size());
      Iterator var10 = stageConfigurations.iterator();

      while(var10.hasNext()) {
         StageConfiguration stageConf = (StageConfiguration)var10.next();
         StageBean stageBean = this.createStageBean(forExecution, library, stageConf, true, false, false, constants, interceptorContextBuilder, user, connections, errors);
         if (stageBean != null) {
            stageBeans.add(stageBean);
         }
      }

      return new PipelineStageBeans(stageBeans);
   }


   /**
    * Creates additional PipelineStageBeans for additional runners. Stages will share stage definition and thus
    * class loader with the first given runner. That includes stages with private class loader as well.
    *
    * @param pipelineStageBeans First runner that should be duplicated.
    * @param interceptorCreatorContextBuilder Builder for interceptor context
    * @param constants Pipeline constants
    * @param errors Any generated errors will be stored in this list
    *
    * @return PipelineStageBeans with new instances of the given stages
    */
   public PipelineStageBeans duplicatePipelineStageBeans(
           StageLibraryTask stageLib,
           PipelineStageBeans pipelineStageBeans,
           InterceptorCreatorContextBuilder interceptorCreatorContextBuilder,
           Map<String, Object> constants,
           String user,
           Map<String, ConnectionConfiguration> connections,
           List<Issue> errors
   ) {
      List<StageBean> stageBeans = new ArrayList(pipelineStageBeans.size());
      Iterator var9 = pipelineStageBeans.getStages().iterator();

      while(var9.hasNext()) {
         StageBean original = (StageBean)var9.next();
         Map<Class, ServiceDefinition> services = original.getServices().stream().collect(Collectors.toMap((c) -> {
            return c.getDefinition().getProvides();
         }, ServiceBean::getDefinition));
         StageDefinition var10002 = original.getDefinition();
         ClassLoaderReleaser var10003 = ClassLoaderReleaser.NOOP_RELEASER;
         StageConfiguration var10004 = original.getConfiguration();
         Objects.requireNonNull(services);
         StageBean stageBean = this.createStage(stageLib, var10002, var10003, var10004, services::get, interceptorCreatorContextBuilder, constants, user, connections, errors);
         if (stageBean != null) {
            stageBeans.add(stageBean);
         }
      }

      return new PipelineStageBeans(stageBeans);
   }

   public ExecutionMode getExecutionMode(PipelineFragmentConfiguration pipelineConf, List<Issue> errors) {
      ExecutionMode mode = null;
      String value = null;
      if (pipelineConf.getConfiguration("executionMode") != null && pipelineConf.getConfiguration("executionMode").getValue() != null) {
         value = pipelineConf.getConfiguration("executionMode").getValue().toString();
      }

      if (value != null) {
         try {
            mode = ExecutionMode.valueOf(value);
         } catch (IllegalArgumentException var6) {
            errors.add(IssueCreator.getPipeline().create("", "executionMode", CreationError.CREATION_070, value));
         }
      } else {
         errors.add(IssueCreator.getPipeline().create("", "executionMode", CreationError.CREATION_071));
      }

      return mode;
   }

   public SparkClusterType getClusterType(PipelineFragmentConfiguration pipelineConf, List<Issue> errors) {
      SparkClusterType clusterType = SparkClusterType.LOCAL;
      String value = null;
      if (pipelineConf.getConfiguration("clusterConfig.clusterType") != null && pipelineConf.getConfiguration("clusterConfig.clusterType").getValue() != null) {
         value = pipelineConf.getConfiguration("clusterConfig.clusterType").getValue().toString();
      }

      if (value != null) {
         try {
            clusterType = SparkClusterType.valueOf(value);
         } catch (IllegalArgumentException var6) {
            errors.add(IssueCreator.getPipeline().create(PipelineGroups.CLUSTER.name(), "clusterConfig.clusterType", CreationError.CREATION_1000, value));
         }
      }

      return clusterType;
   }


   /**
    * Create new instance of StageBean.
    *
    * This method can be used outside of pipeline context (for example for detached stage).
    *
    * @param forExecution If the instance is going to be used for execution (and for example private classloaders must be respected)
    * @param library Stage Library from which a definition will be loaded
    * @param stageConf Stage configuration
    * @param errorStage True if the stage needs to be declared as error stage
    * @param pipelineLifecycleStage True if the stage needs to be declared as pipeline lifecycle stage
    * @param constants Pipeline constants (runtime parameters)
    * @param user The user who is creating the pipeline
    * @param connections A map of Connections
    * @param errors List where all errors will be persisted
    * @return New StageBean instance or null on any error
    */
   public StageBean createStageBean(
           boolean forExecution,
           StageLibraryTask library,
           StageConfiguration stageConf,
           boolean validateAnnotations,
           boolean errorStage,
           boolean pipelineLifecycleStage,
           Map<String, Object> constants,
           InterceptorCreatorContextBuilder interceptorContextBuilder,
           String user,
           Map<String, ConnectionConfiguration> connections,
           List<Issue> errors
   ) {
      IssueCreator issueCreator = IssueCreator.getStage(stageConf.getInstanceName());
      StageBean bean = null;
      StageDefinition stageDef = library.getStage(stageConf.getLibrary(), stageConf.getStageName(), forExecution);
      if (stageDef != null) {
         if (validateAnnotations) {
            if (pipelineLifecycleStage) {
               if (!stageDef.isPipelineLifecycleStage()) {
                  errors.add(issueCreator.create(CreationError.CREATION_018, stageDef.getLibraryLabel(), stageDef.getLabel(), stageConf.getStageVersion()));
               }
            } else if (stageDef.isErrorStage() != errorStage) {
               if (stageDef.isErrorStage()) {
                  errors.add(issueCreator.create(CreationError.CREATION_007, stageDef.getLibraryLabel(), stageDef.getLabel(), stageConf.getStageVersion()));
               } else {
                  errors.add(issueCreator.create(CreationError.CREATION_008, stageDef.getLibraryLabel(), stageDef.getLabel(), stageConf.getStageVersion()));
               }
            }
         }

         bean = this.createStage(library, stageDef, library, stageConf, (serviceClass) -> {
            return library.getServiceDefinition((Class) serviceClass, true);
         }, interceptorContextBuilder, constants, user, connections, errors);
      } else if (library.getLegacyStageLibs().contains(stageConf.getLibrary())) {
         errors.add(issueCreator.create(CreationError.CREATION_072, stageConf.getLibrary()));
      } else {
         errors.add(issueCreator.create(CreationError.CREATION_006, stageConf.getLibrary(), stageConf.getStageName(), stageConf.getStageVersion()));
      }

      return bean;
   }

   public static StageConfiguration getPipelineConfAsStageConf(PipelineFragmentConfiguration pipelineConf) {
      return new StageConfiguration(null, "none", "pipeline", pipelineConf.getVersion(), pipelineConf.getConfiguration(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
   }

   public static StageConfiguration getRulesConfAsStageConf(RuleDefinitions ruleDefinitions) {
      return new StageConfiguration(null, "none", "pipeline", ruleDefinitions.getVersion(), ruleDefinitions.getConfiguration() != null ? ruleDefinitions.getConfiguration() : Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
   }

   private PipelineConfigBean createPipelineConfigs(
           PipelineConfiguration pipelineConf,
           List<Issue> errors,
           Map<String, Object> runtimeParameters,
           String user,
           Map<String, ConnectionConfiguration> connections
   ) {
      PipelineConfigBean pipelineConfigBean = new PipelineConfigBean();
      StageConfiguration stageConf = getPipelineConfAsStageConf(pipelineConf);
      ConfigInjector.StageInjectorContext context = new ConfigInjector.StageInjectorContext(PIPELINE_DEFINITION, stageConf, runtimeParameters, user, connections, errors);
      if (ConfigInjector.get().createConfigBeans(pipelineConfigBean, "", context)) {
         Config parametersConfigConf = stageConf.getConfig("constants");
         ConfigDefinition parametersConfigDef = (ConfigDefinition)PIPELINE_DEFINITION.getConfigDefinitionsMap().get("constants");
         if (parametersConfigConf != null) {
            try {
               ConfigInjector.get().injectConfigValue(pipelineConfigBean, PipelineConfigBean.class.getField("constants"), parametersConfigConf.getValue(), parametersConfigDef, new ConfigInjector.StageInjectorContext(context, Collections.EMPTY_MAP));
            } catch (NoSuchFieldException var14) {
               IssueCreator issueCreator = IssueCreator.getStage(stageConf.getStageName());
               errors.add(issueCreator.create(CreationError.CREATION_000, "pipeline", parametersConfigDef.getLabel(), var14.toString()));
               pipelineConfigBean.constants = Collections.EMPTY_MAP;
            }
         }

         Map<String, Object> resolvedConstants = pipelineConfigBean.constants;
         if (pipelineConfigBean.constants == null) {
            pipelineConfigBean.constants = Collections.emptyMap();
            resolvedConstants = Collections.emptyMap();
         } else if (runtimeParameters != null) {
            Iterator var15 = runtimeParameters.keySet().iterator();

            while(var15.hasNext()) {
               String key = (String)var15.next();
               if (resolvedConstants.containsKey(key)) {
                  resolvedConstants.put(key, runtimeParameters.get(key));
               }
            }
         }

         ConfigInjector.get().injectConfigs(pipelineConfigBean, "", new ConfigInjector.StageInjectorContext(context, pipelineConfigBean.constants));
         if (runtimeParameters != null) {
            pipelineConfigBean.constants = resolvedConstants;
         }
      }

      return pipelineConfigBean;
   }

   private PipelineFragmentConfigBean createFragmentConfigs(
           PipelineFragmentConfiguration pipelineConf,
           List<Issue> errors,
           Map<String, Object> runtimeParameters,
           String user,
           Map<String, ConnectionConfiguration> connections) {
      PipelineFragmentConfigBean pipelineConfigBean = new PipelineFragmentConfigBean();
      StageConfiguration stageConf = getPipelineConfAsStageConf(pipelineConf);
      ConfigInjector.StageInjectorContext context = new ConfigInjector.StageInjectorContext(FRAGMENT_DEFINITION, stageConf, runtimeParameters, user, connections, errors);
      if (ConfigInjector.get().createConfigBeans(pipelineConfigBean, "", context)) {
         Config parametersConfigConf = stageConf.getConfig("constants");
         ConfigDefinition parametersConfigDef = FRAGMENT_DEFINITION.getConfigDefinitionsMap().get("constants");
         if (parametersConfigConf != null) {
            try {
               ConfigInjector.get().injectConfigValue(pipelineConfigBean, PipelineFragmentConfigBean.class.getField("constants"), parametersConfigConf.getValue(), parametersConfigDef, new ConfigInjector.StageInjectorContext(context, Collections.EMPTY_MAP));
            } catch (NoSuchFieldException var14) {
               IssueCreator issueCreator = IssueCreator.getStage(stageConf.getStageName());
               errors.add(issueCreator.create(CreationError.CREATION_000, "pipeline", parametersConfigDef.getLabel(), var14.toString()));
               pipelineConfigBean.constants = Collections.EMPTY_MAP;
            }
         }

         Map resolvedConstants = pipelineConfigBean.constants;
         if (pipelineConfigBean.constants == null) {
            pipelineConfigBean.constants = Collections.emptyMap();
            resolvedConstants = Collections.emptyMap();
         } else if (runtimeParameters != null) {
            Iterator var15 = runtimeParameters.keySet().iterator();

            while(var15.hasNext()) {
               String key = (String)var15.next();
               if (resolvedConstants.containsKey(key)) {
                  resolvedConstants.put(key, runtimeParameters.get(key));
               }
            }
         }

         ConfigInjector.get().injectConfigs(pipelineConfigBean, "", new ConfigInjector.StageInjectorContext(context, pipelineConfigBean.constants));
         if (runtimeParameters != null) {
            pipelineConfigBean.constants = resolvedConstants;
         }
      }

      return pipelineConfigBean;
   }
   StageBean createStage(
           StageLibraryTask stageLib,
           StageDefinition stageDef,
           ClassLoaderReleaser classLoaderReleaser,
           StageConfiguration stageConf,
           Function<Class, ServiceDefinition> serviceDefinitionResolver,
           InterceptorCreatorContextBuilder interceptorContextBuilder,
           Map<String, Object> pipelineConstants,
           String user,
           Map<String, ConnectionConfiguration> connections,
           List<Issue> errors) {
      ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

      Stage stage;
      try {
         Thread.currentThread().setContextClassLoader(stageDef.getStageClassLoader());
         stage = this.createStageInstance(stageDef, stageConf.getInstanceName(), errors);
         if (stage != null) {
            ConfigInjector.get().injectStage(stage, stageDef, stageConf, pipelineConstants, user, connections, errors);
         }
      } finally {
         Thread.currentThread().setContextClassLoader(classLoader);
      }

      StageConfigBean stageConfigBean = new StageConfigBean();
      ConfigInjector.get().injectStage(stageConfigBean, stageDef, stageConf, pipelineConstants, user, connections, errors);
      ArrayList services = new ArrayList();
      Iterator var15 = stageConf.getServices().iterator();

      while(var15.hasNext()) {
         ServiceConfiguration serviceConf = (ServiceConfiguration)var15.next();
         ServiceDefinition serviceDef = (ServiceDefinition)serviceDefinitionResolver.apply(serviceConf.getService());
         ServiceBean serviceBean = this.createService(stageConf.getInstanceName(), serviceDef, classLoaderReleaser, serviceConf, pipelineConstants, user, connections, errors);
         if (serviceBean != null) {
            services.add(serviceBean);
         }
      }

      if (!errors.isEmpty()) {
         return null;
      } else {
         return new StageBean(stageDef, stageConf, stageConfigBean, stage, classLoaderReleaser, services, this.createInterceptors(stageLib, stageConf, stageDef, interceptorContextBuilder, InterceptorType.PRE_STAGE, errors), this.createInterceptors(stageLib, stageConf, stageDef, interceptorContextBuilder, InterceptorType.POST_STAGE, errors));
      }
   }

   private Stage createStageInstance(StageDefinition stageDef, String stageName, List<Issue> errors) {
      Stage stage = null;

      try {
         stage = (Stage)stageDef.getStageClass().newInstance();
      } catch (IllegalAccessException | InstantiationException var7) {
         IssueCreator issueCreator = IssueCreator.getStage(stageName);
         errors.add(issueCreator.create(CreationError.CREATION_000, "stage", stageDef.getLabel(), var7.toString()));
      }

      return stage;
   }

   ServiceBean createService(
           String stageName,
           ServiceDefinition serviceDef,
           ClassLoaderReleaser classLoaderReleaser,
           ServiceConfiguration serviceConf,
           Map<String, Object> pipelineConstants,
           String user,
           Map<String, ConnectionConfiguration> connections,
           List<Issue> errors
   ) {
      Utils.checkNotNull(serviceDef, "ServiceDefinition for " + serviceConf.getService().getName());
      ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

      Service service;
      try {
         Thread.currentThread().setContextClassLoader(serviceDef.getStageClassLoader());
         service = this.createServiceInstance(stageName, serviceDef, errors);
         if (service != null) {
            ConfigInjector.get().injectService(service, stageName, serviceDef, serviceConf, pipelineConstants, user, connections, errors);
         }
      } finally {
         Thread.currentThread().setContextClassLoader(classLoader);
      }

      return errors.isEmpty() ? new ServiceBean(serviceDef, serviceConf, service, classLoaderReleaser) : null;
   }

   private Service createServiceInstance(String stageName, ServiceDefinition serviceDef, List<Issue> errors) {
      Service service = null;

      try {
         service = (Service)serviceDef.getKlass().newInstance();
      } catch (IllegalAccessException | InstantiationException var7) {
         IssueCreator issueCreator = IssueCreator.getService(stageName, serviceDef.getKlass().getName());
         errors.add(issueCreator.create(CreationError.CREATION_000, "service", serviceDef.getKlass().getName(), var7.toString()));
      }

      return service;
   }

   /**
    * Create interceptors for given stage.
    */
   public List<InterceptorBean> createInterceptors(
           StageLibraryTask stageLib,
           StageConfiguration stageConfiguration,
           StageDefinition stageDefinition,
           InterceptorCreatorContextBuilder contextBuilder,
           InterceptorCreator.InterceptorType interceptorType,
           List<Issue> issues
   ) {
      List beans = new ArrayList();
      if (contextBuilder == null) {
         return beans;
      } else {
         Iterator var8 = stageLib.getInterceptorDefinitions().iterator();

         while(var8.hasNext()) {
            InterceptorDefinition definition = (InterceptorDefinition)var8.next();
            InterceptorBean bean = this.createInterceptor(stageLib, definition, stageConfiguration, stageDefinition, contextBuilder, interceptorType, issues);
            if (bean != null) {
               beans.add(bean);
            }
         }

         return beans;
      }
   }

   /**
    * Create a default interceptor for given InterceptorDefinition. This method might
    * return null as the underlying interface for default creation allows it as well -
    * in such case no interceptor is needed.
    */
   public InterceptorBean createInterceptor(
           StageLibraryTask stageLib,
           InterceptorDefinition definition,
           StageConfiguration stageConfiguration,
           StageDefinition stageDefinition,
           InterceptorCreatorContextBuilder contextBuilder,
           InterceptorCreator.InterceptorType interceptorType,
           List<Issue> issues
   ) {
      ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
      InterceptorCreator.Context context = contextBuilder.buildFor(definition.getLibraryDefinition().getName(), definition.getKlass().getName(), stageConfiguration, stageDefinition, interceptorType);

      InterceptorBean var12;
      try {
         Thread.currentThread().setContextClassLoader(definition.getStageClassLoader());
         InterceptorCreator creator = (InterceptorCreator)definition.getDefaultCreator().newInstance();
         Interceptor interceptor = creator.create(context);
         if (interceptor == null) {
            var12 = null;
            return var12;
         }

         var12 = new InterceptorBean(definition, interceptor, stageLib);
      } catch (InstantiationException | IllegalAccessException var16) {
         LOG.debug("Can't instantiate interceptor: {}", var16.toString(), var16);
         IssueCreator issueCreator = IssueCreator.getStage(stageDefinition.getName());
         issues.add(issueCreator.create(CreationError.CREATION_000, "interceptor", definition.getKlass().getName(), var16.toString()));
         return null;
      } finally {
         Thread.currentThread().setContextClassLoader(classLoader);
      }

      return var12;
   }
}
