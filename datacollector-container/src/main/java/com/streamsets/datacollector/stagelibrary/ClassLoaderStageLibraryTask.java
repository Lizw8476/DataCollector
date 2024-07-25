package com.streamsets.datacollector.stagelibrary;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Splitter;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Sets;
import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.config.CredentialStoreDefinition;
import com.streamsets.datacollector.config.ErrorHandlingChooserValues;
import com.streamsets.datacollector.config.InterceptorDefinition;
import com.streamsets.datacollector.config.LineagePublisherDefinition;
import com.streamsets.datacollector.config.PipelineDefinition;
import com.streamsets.datacollector.config.PipelineFragmentDefinition;
import com.streamsets.datacollector.config.PipelineLifecycleStageChooserValues;
import com.streamsets.datacollector.config.PipelineRulesDefinition;
import com.streamsets.datacollector.config.PipelineTestStageChooserValues;
import com.streamsets.datacollector.config.PrivateClassLoaderDefinition;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.ServiceDependencyDefinition;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.config.StageLibraryDelegateDefinitition;
import com.streamsets.datacollector.config.StatsTargetChooserValues;
import com.streamsets.datacollector.definition.ConnectionDefinitionExtractor;
import com.streamsets.datacollector.definition.ConnectionVerifierDefinition;
import com.streamsets.datacollector.definition.ConnectionVerifierDefinitionExtractor;
import com.streamsets.datacollector.definition.CredentialStoreDefinitionExtractor;
import com.streamsets.datacollector.definition.EventDefinitionExtractor;
import com.streamsets.datacollector.definition.InterceptorDefinitionExtractor;
import com.streamsets.datacollector.definition.LineagePublisherDefinitionExtractor;
import com.streamsets.datacollector.definition.ServiceDefinitionExtractor;
import com.streamsets.datacollector.definition.StageDefinitionExtractor;
import com.streamsets.datacollector.definition.StageLibraryDefinitionExtractor;
import com.streamsets.datacollector.definition.StageLibraryDelegateDefinitionExtractor;
import com.streamsets.datacollector.el.RuntimeEL;
import com.streamsets.datacollector.json.JacksonJsonMapperBasic;
import com.streamsets.datacollector.json.JacksonJsonMapperKaitai;
import com.streamsets.datacollector.json.JacksonJsonMapperRich;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.restapi.bean.*;
import com.streamsets.datacollector.runner.ServiceRuntime;
import com.streamsets.datacollector.runner.StageLibraryDelegateRuntime;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.impl.LocaleInContext;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import javax.inject.Inject;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.apache.commons.pool2.BaseKeyedPooledObjectFactory;
import org.apache.commons.pool2.KeyedObjectPool;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.apache.commons.pool2.impl.GenericKeyedObjectPool;
import org.apache.commons.pool2.impl.GenericKeyedObjectPoolConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClassLoaderStageLibraryTask extends AbstractTask implements StageLibraryTask {
   public static final String MAX_PRIVATE_STAGE_CLASS_LOADERS_KEY = "max.stage.private.classloaders";
   public static final int MAX_PRIVATE_STAGE_CLASS_LOADERS_DEFAULT = 50;
   public static final String JAVA_UNSUPPORTED_REGEXP = "java.unsupported.regexp";
   public static final String MIN_SDC_VERSION = "min.sdc.version";
   private static final String CONFIG_LIBRARY_ALIAS_PREFIX = "library.alias.";
   private static final String CONFIG_STAGE_ALIAS_PREFIX = "stage.alias.";
   public static final String CONFIG_LOAD_THREADS_MAX = "stagelibs.load.threads.max";
   public static final int DEFAULT_LOAD_THREADS_MAX = Runtime.getRuntime().availableProcessors();
   private static final String DEFAULT_REQUIRED_STAGELIBS = "";
   private static final String ADDITIONAL = "additional";
   private static final String PRIVATE_POOL_ACTIVE = "active";
   private static final String PRIVATE_POOL_IDLE = "idle";
   private static final String PRIVATE_POOL_MAX = "max";
   private static final Logger LOG = LoggerFactory.getLogger(ClassLoaderStageLibraryTask.class);
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final Map libraryNameAliases;
   private final Map stageNameAliases;
   private final Configuration configuration;
   private List stageClassLoaders;
   private List<StageLibraryDefinition> stageLibraries;
   private Map stageLibraryMap;
   private Map stageMap;
   private List stageList;
   private List lineagePublisherDefinitions;
   private Map lineagePublisherDefinitionMap;
   private List credentialStoreDefinitions;
   private LoadingCache localizedStageList;
   private List serviceList;
   private Map serviceMap;
   private List interceptorList;
   private List delegateList;
   private Map delegateMap;
   private Map connectionMap;
   private Map connectionVerifierMap;
   private ObjectMapper json;
   private KeyedObjectPool privateClassLoaderPool;
   private Map gaugeMap;
   private final Map eventDefinitionMap = new HashMap();
   private volatile List repositoryManifestList = null;
   private List stageDefinitionMinimalList;
   private boolean usingCspDeployment;
   private Method duplicateClassLoaderMethod;
   private Method getClassLoaderKeyMethod;
   private Method isPrivateClassLoaderMethod;

   public static String getIgnoreStageDefinitions() {
      String propertyName = "ignore.stage.definitions";
      if (Boolean.getBoolean("streamsets.cloud")) {
         propertyName = "cloud." + propertyName;
      }

      return propertyName;
   }

   @Inject
   public ClassLoaderStageLibraryTask(RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration) {
      super("stageLibrary");
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.configuration = configuration;
      Map aliases = new HashMap();
      Iterator var5 = configuration.getSubSetConfiguration("library.alias.").getValues().entrySet().iterator();

      Map.Entry entry;
      while(var5.hasNext()) {
         entry = (Map.Entry)var5.next();
         aliases.put(((String)entry.getKey()).substring("library.alias.".length()), (String)entry.getValue());
      }

      this.libraryNameAliases = ImmutableMap.copyOf(aliases);
      aliases.clear();
      var5 = configuration.getSubSetConfiguration("stage.alias.").getValues().entrySet().iterator();

      while(var5.hasNext()) {
         entry = (Map.Entry)var5.next();
         aliases.put(((String)entry.getKey()).substring("stage.alias.".length()), (String)entry.getValue());
      }

      this.stageNameAliases = ImmutableMap.copyOf(aliases);
      this.usingCspDeployment = StringUtils.isNotEmpty(this.configuration.get("dpm.remote.csp.deployment.id", null));
   }

   private void resolveClassLoaderMethods(ClassLoader cl) {
      if (cl.getClass().getSimpleName().equals("SDCClassLoader")) {
         try {
            this.duplicateClassLoaderMethod = cl.getClass().getMethod("duplicateStageClassLoader");
            this.getClassLoaderKeyMethod = cl.getClass().getMethod("getName");
            this.isPrivateClassLoaderMethod = cl.getClass().getMethod("isPrivate");
         } catch (Exception var3) {
            throw new Error(var3);
         }
      } else {
         LOG.warn("No SDCClassLoaders available, there is no class isolation");
      }

   }

   private Object invoke(Method method, ClassLoader cl, Class returnType) {
      try {
         return method.invoke(cl);
      } catch (Exception var5) {
         throw new Error(var5);
      }
   }

   private ClassLoader duplicateClassLoader(ClassLoader cl) {
      return this.duplicateClassLoaderMethod == null ? cl : (ClassLoader)this.invoke(this.duplicateClassLoaderMethod, cl, ClassLoader.class);
   }

   private String getClassLoaderKey(ClassLoader cl) {
      return this.getClassLoaderKeyMethod == null ? "key" : (String)this.invoke(this.getClassLoaderKeyMethod, cl, String.class);
   }

   private boolean isPrivateClassLoader(ClassLoader cl) {
      if (cl != this.getClass().getClassLoader()) {
         return this.isPrivateClassLoaderMethod == null ? false : (Boolean)this.invoke(this.isPrivateClassLoaderMethod, cl, Boolean.class);
      } else {
         return false;
      }
   }

   public void initTask() {
      super.initTask();
      this.stageClassLoaders = this.runtimeInfo.getStageLibraryClassLoaders();
      if (!this.stageClassLoaders.isEmpty()) {
         this.resolveClassLoaderMethods((ClassLoader)this.stageClassLoaders.get(0));
      }

      String javaVersion = System.getProperty("java.version");
      Version sdcVersion = new Version(this.buildInfo.getVersion());
      this.json = ObjectMapperFactory.get();
      this.stageLibraries = new ArrayList();
      this.stageLibraryMap = new HashMap();
      this.stageList = new ArrayList();
      this.stageMap = new HashMap();
      this.lineagePublisherDefinitions = new ArrayList();
      this.lineagePublisherDefinitionMap = new HashMap();
      this.credentialStoreDefinitions = new ArrayList();
      this.serviceList = new ArrayList();
      this.serviceMap = new HashMap();
      this.interceptorList = new ArrayList();
      this.delegateList = new ArrayList();
      this.delegateMap = new HashMap();
      this.connectionMap = new HashMap();
      this.connectionVerifierMap = new HashMap();

      try {
         RuntimeEL.loadRuntimeConfiguration(this.runtimeInfo);
         DataCollectorServices.instance().put("com.streamsets.pipeline.api.ext.json.JsonMapper", new JacksonJsonMapperBasic());
         DataCollectorServices.instance().put("com.streamsets.pipeline.api.ext.json.JsonMapperForOffsets", new JacksonJsonMapperRich());
         DataCollectorServices.instance().put("com.streamsets.pipeline.api.ext.json.JsonMapperForKaitai", new JacksonJsonMapperKaitai());
      } catch (IOException var14) {
         throw new RuntimeException(Utils.format("Could not load runtime configuration, '{}'", new Object[]{var14.toString()}), var14);
      }

      try {
         long start = System.currentTimeMillis();
         int maxThreads = this.configuration.get("stagelibs.load.threads.max", DEFAULT_LOAD_THREADS_MAX);
         List failure = Collections.synchronizedList(new ArrayList());
         ArrayBlockingQueue queue = new ArrayBlockingQueue(Math.max(this.stageClassLoaders.size(), 1));
         queue.addAll(this.stageClassLoaders);
         ExecutorService executor = Executors.newFixedThreadPool(maxThreads);

         for(int i = 0; i < maxThreads; ++i) {
            executor.execute(() -> {
               LocaleInContext.set(Locale.getDefault());

               ClassLoader cl;
               while((cl = (ClassLoader)queue.poll()) != null) {
                  try {
                     this.loadStageLibrary(cl, javaVersion, sdcVersion);
                  } catch (Throwable var7) {
                     LOG.error("Error while loading stage library", var7);
                     failure.add(StageLibraryUtils.getLibraryName(cl));
                  }
               }

            });
         }

         executor.shutdown();
         if (!executor.awaitTermination(20L, TimeUnit.MINUTES)) {
            throw new RuntimeException("Did not load all stage libraries in 20 minutes.");
         }

         if (!failure.isEmpty()) {
            throw new RuntimeException("The following stage libraries failed to load: " + String.join(", ", failure) + ". ");
         }

         LOG.info("Loaded {} libraries with a total of {} stages, {} lineage publishers, {} services, {} interceptors, {} delegates, {} credentialStores, {} connections, and {} connection verifiers in {}", new Object[]{this.stageLibraries.size(), this.stageList.size(), this.lineagePublisherDefinitions.size(), this.serviceList.size(), this.interceptorList.size(), this.delegateList.size(), this.credentialStoreDefinitions.size(), this.connectionMap.size(), this.connectionVerifierMap.size(), DurationFormatUtils.formatDuration(System.currentTimeMillis() - start, "H:m:s.S", false)});
      } catch (InterruptedException var15) {
         throw new RuntimeException("Failed loading stage libraries", var15);
      } finally {
         LocaleInContext.set(null);
      }

      this.stageLibraries = ImmutableList.copyOf(this.stageLibraries);
      this.stageLibraryMap = ImmutableMap.copyOf(this.stageLibraryMap);
      this.stageList = ImmutableList.copyOf(this.stageList);
      this.stageMap = ImmutableMap.copyOf(this.stageMap);
      this.lineagePublisherDefinitions = ImmutableList.copyOf(this.lineagePublisherDefinitions);
      this.lineagePublisherDefinitionMap = ImmutableMap.copyOf(this.lineagePublisherDefinitionMap);
      this.credentialStoreDefinitions = ImmutableList.copyOf(this.credentialStoreDefinitions);
      this.serviceList = ImmutableList.copyOf(this.serviceList);
      this.serviceMap = ImmutableMap.copyOf(this.serviceMap);
      this.interceptorList = ImmutableList.copyOf(this.interceptorList);
      this.delegateList = ImmutableList.copyOf(this.delegateList);
      this.delegateMap = ImmutableMap.copyOf(this.delegateMap);
      this.connectionMap = ImmutableMap.copyOf(this.connectionMap);
      this.connectionVerifierMap = ImmutableMap.copyOf(this.connectionVerifierMap);
      this.localizedStageList = CacheBuilder.newBuilder().build(new CacheLoader<Locale, List>() {
         public List load(Locale key) throws Exception {
            List list = new ArrayList();
            Iterator var3 = ClassLoaderStageLibraryTask.this.stageList.iterator();

            while(var3.hasNext()) {
               StageDefinition stage = (StageDefinition)var3.next();
               list.add(stage.localize());
            }

            return list;
         }
      });
      this.validateAllServicesAvailable();
      this.validateStageVersions(this.stageList);
      this.validateServices(this.stageList, this.serviceList);
      this.validateDelegates(this.delegateList);
      this.validateRequiredStageLibraries();
      ErrorHandlingChooserValues.setErrorHandlingOptions(this);
      StatsTargetChooserValues.setStatsTargetOptions(this);
      PipelineLifecycleStageChooserValues.setHandlingOptions(this);
      PipelineTestStageChooserValues.setHandlingOptions(this);
      GenericKeyedObjectPoolConfig poolConfig = new GenericKeyedObjectPoolConfig();
      poolConfig.setJmxEnabled(false);
      int maxPrivateClassloaders = this.configuration.get("max.stage.private.classloaders", 50);
      poolConfig.setMaxTotal(maxPrivateClassloaders);
      poolConfig.setMinEvictableIdleTimeMillis(-1L);
      poolConfig.setNumTestsPerEvictionRun(0);
      poolConfig.setMaxIdlePerKey(-1);
      poolConfig.setMinIdlePerKey(0);
      poolConfig.setMaxTotalPerKey(-1);
      poolConfig.setBlockWhenExhausted(false);
      poolConfig.setMaxWaitMillis(0L);
      this.privateClassLoaderPool = new GenericKeyedObjectPool(new ClassLoaderFactory(this.stageClassLoaders), poolConfig);
      this.gaugeMap = (Map)MetricsConfigurator.createFrameworkGauge(this.runtimeInfo.getMetrics(), "classloader.private", "runtime", null).getValue();
      this.gaugeMap.put("active", new AtomicInteger(0));
      this.gaugeMap.put("idle", new AtomicInteger(0));
      this.gaugeMap.put("max", maxPrivateClassloaders);
      if (!Boolean.getBoolean("streamsets.cloud") && !this.usingCspDeployment) {
         Thread thread = new Thread(this::getRepositoryManifestList);
         thread.setDaemon(true);
         thread.setName("ManifestFetcher");
         thread.start();
      }

   }

   @VisibleForTesting
   void validateRequiredStageLibraries() {
      Set installedLibraries = (Set)this.stageLibraries.stream().map(StageLibraryDefinition::getName).collect(Collectors.toSet());
      Set requiredLibraries = new HashSet();
      String config = this.configuration.get("stagelibs.required", "");
      String[] var4 = config.split(",");
      int var5 = var4.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String stageLib = var4[var6];
         if (!stageLib.isEmpty()) {
            requiredLibraries.add(stageLib);
         }
      }

      Set missingLibraries = Sets.difference(requiredLibraries, installedLibraries);
      if (!missingLibraries.isEmpty()) {
         throw new RuntimeException(Utils.format("Some required stage libraries are missing: {}", new Object[]{StringUtils.join(missingLibraries, ", ")}));
      }
   }

   private void validateAllServicesAvailable() {
      List missingServices = new LinkedList();
      Iterator var2 = this.stageList.iterator();

      while(var2.hasNext()) {
         StageDefinition stage = (StageDefinition)var2.next();
         Iterator var4 = stage.getServices().iterator();

         while(var4.hasNext()) {
            ServiceDependencyDefinition service = (ServiceDependencyDefinition)var4.next();
            if (!this.serviceMap.containsKey(service.getServiceClass())) {
               missingServices.add(Utils.format("Stage {} is missing service {}", new Object[]{stage.getName(), service.getServiceClass().getName()}));
            }
         }
      }

      if (!missingServices.isEmpty()) {
         throw new RuntimeException("Missing services: " + StringUtils.join(missingServices, ", "));
      } else {
         List unsupportedServices = new LinkedList();
         Iterator var7 = this.serviceList.iterator();

         while(var7.hasNext()) {
            ServiceDefinition serviceDefinition = (ServiceDefinition)var7.next();
            if (!ServiceRuntime.supports(serviceDefinition.getProvides())) {
               unsupportedServices.add(serviceDefinition.getProvides().toString());
            }
         }

         if (!unsupportedServices.isEmpty()) {
            throw new RuntimeException("Unsupported services: " + StringUtils.join(unsupportedServices, ", "));
         }
      }
   }

   protected void stopTask() {
      if (this.privateClassLoaderPool != null) {
         this.privateClassLoaderPool.close();
      }

      super.stopTask();
   }

   String getPropertyFromLibraryProperties(ClassLoader cl, String property, String defaultValue) throws IOException {
      InputStream is = cl.getResourceAsStream("data-collector-library.properties");

      String var6;
      label40: {
         try {
            if (is != null) {
               Properties props = new Properties();
               props.load(is);
               var6 = props.getProperty(property, defaultValue);
               break label40;
            }
         } catch (Throwable var8) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (is != null) {
            is.close();
         }

         return null;
      }

      if (is != null) {
         is.close();
      }

      return var6;
   }

   Set loadIgnoreStagesList(StageLibraryDefinition libDef) throws IOException {
      Set ignoreStages = new HashSet();
      String ignore = this.getPropertyFromLibraryProperties(libDef.getClassLoader(), getIgnoreStageDefinitions(), "");
      if (!StringUtils.isEmpty(ignore)) {
         ignoreStages.addAll(Splitter.on(",").trimResults().splitToList(ignore));
      }

      return ignoreStages;
   }

   List removeIgnoreStagesFromList(StageLibraryDefinition libDef, List stages) throws IOException {
      List list = new ArrayList();
      Set ignoreStages = this.loadIgnoreStagesList(libDef);
      Iterator iterator = stages.iterator();

      while(iterator.hasNext()) {
         String stage = (String)iterator.next();
         if (ignoreStages.contains(stage)) {
            LOG.debug("Ignoring stage class '{}' from library '{}'", stage, libDef.getName());
         } else {
            list.add(stage);
         }
      }

      return list;
   }

   private void loadStageLibrary(ClassLoader cl, String javaVersion, Version sdcVersion) {
      LOG.debug("Found stage library '{}'", StageLibraryUtils.getLibraryName(cl));
      Map localStageMap = new HashMap();
      List localStageList = new LinkedList();
      List localLineagePublisherDefinitions = new LinkedList();
      Map localLineagePublisherDefinitionMap = new HashMap();
      List localCredentialStoreDefinitions = new LinkedList();
      List localServiceList = new LinkedList();
      Map localServiceMap = new HashMap();
      List localInterceptorList = new LinkedList();
      List localDelegateList = new LinkedList();
      Map localDelegateMap = new HashMap();
      Map localEventDefinitionMap = new HashMap();
      List<ConnectionDefinition> localConnectionList = new LinkedList();
      List<ConnectionVerifierDefinition> localConnectionVerifierList = new LinkedList();

      try {
         String unsupportedJvmVersion = this.getPropertyFromLibraryProperties(cl, "java.unsupported.regexp", null);
         if (!StringUtils.isEmpty(unsupportedJvmVersion)) {
            if (javaVersion.matches(unsupportedJvmVersion)) {
               LOG.warn("Can't load stages from {} since they are not compatible with current JVM version", StageLibraryUtils.getLibraryName(cl));
               return;
            }

            LOG.debug("Stage lib {} passed java compatibility test for '{}'", StageLibraryUtils.getLibraryName(cl), unsupportedJvmVersion);
         }

         String minSdcVersion = this.getPropertyFromLibraryProperties(cl, "min.sdc.version", null);
         if (!StringUtils.isEmpty(minSdcVersion) && !sdcVersion.isGreaterOrEqualTo(minSdcVersion)) {
            throw new IllegalArgumentException(Utils.format("Can't load stage library '{}' as it requires at least SDC version {} whereas current version is {}", new Object[]{StageLibraryUtils.getLibraryName(cl), minSdcVersion, this.buildInfo.getVersion()}));
         } else {
            StageLibraryDefinition libDef = StageLibraryDefinitionExtractor.get().extract(cl);
            libDef.setVersion(this.getPropertyFromLibraryProperties(cl, "version", ""));
            LOG.debug("Loading stages and plugins from library '{}' on version {}", libDef.getName(), libDef.getVersion());
            synchronized(this.stageLibraries) {
               this.stageLibraries.add(libDef);
            }

            synchronized(this.stageLibraryMap) {
               this.stageLibraryMap.put(libDef.getName(), libDef);
            }

            Iterator var20 = this.loadClassesFromResource(libDef, cl, "PipelineStages.json").iterator();

            Class klass;
            String key;
            while(var20.hasNext()) {
               klass = (Class)var20.next();
               StageDefinition stage = StageDefinitionExtractor.get().extract(libDef, klass, Utils.formatL("Library='{}'", new Object[]{libDef.getName()}));
               key = this.createKey(libDef.getName(), stage.getName());
               LOG.debug("Loaded stage '{}'  version {}", key, stage.getVersion());
               localStageList.add(stage);
               localStageMap.put(key, stage);
               Iterator var24 = stage.getEventDefs().iterator();

               while(var24.hasNext()) {
                  Class eventDefClass = (Class)var24.next();
                  if (!localEventDefinitionMap.containsKey(eventDefClass.getCanonicalName())) {
                     localEventDefinitionMap.put(eventDefClass.getCanonicalName(), EventDefinitionExtractor.get().extractEventDefinition(eventDefClass));
                  }
               }
            }

            synchronized(this.stageMap) {
               this.stageMap.putAll(localStageMap);
            }

            synchronized(this.stageList) {
               this.stageList.addAll(localStageList);
            }

            synchronized(this.eventDefinitionMap) {
               this.eventDefinitionMap.putAll(localEventDefinitionMap);
            }

            var20 = this.loadClassesFromResource(libDef, cl, "LineagePublishers.json").iterator();

            while(var20.hasNext()) {
               klass = (Class)var20.next();
               LineagePublisherDefinition lineage = LineagePublisherDefinitionExtractor.get().extract(libDef, klass);
               key = this.createKey(libDef.getName(), lineage.getName());
               LOG.debug("Loaded lineage plugin '{}'", key);
               localLineagePublisherDefinitions.add(lineage);
               localLineagePublisherDefinitionMap.put(key, lineage);
            }

            synchronized(this.lineagePublisherDefinitions) {
               this.lineagePublisherDefinitions.addAll(localLineagePublisherDefinitions);
            }

            synchronized(this.lineagePublisherDefinitionMap) {
               this.lineagePublisherDefinitionMap.putAll(localLineagePublisherDefinitionMap);
            }

            var20 = this.loadClassesFromResource(libDef, cl, "CredentialStores.json").iterator();

            while(var20.hasNext()) {
               klass = (Class)var20.next();
               CredentialStoreDefinition def = CredentialStoreDefinitionExtractor.get().extract(libDef, klass);
               key = this.createKey(libDef.getName(), def.getName());
               LOG.debug("Loaded credential store '{}'", key);
               localCredentialStoreDefinitions.add(def);
            }

            synchronized(this.credentialStoreDefinitions) {
               this.credentialStoreDefinitions.addAll(localCredentialStoreDefinitions);
            }

            var20 = this.loadClassesFromResource(libDef, cl, "Services.json").iterator();

            while(var20.hasNext()) {
               klass = (Class)var20.next();
               ServiceDefinition def = ServiceDefinitionExtractor.get().extract(libDef, klass);
               LOG.debug("Loaded service for '{}'", def.getProvides().getCanonicalName());
               localServiceList.add(def);
               localServiceMap.put(def.getProvides(), def);
            }

            synchronized(this.serviceList) {
               this.serviceList.addAll(localServiceList);
            }

            synchronized(this.serviceMap) {
               this.serviceMap.putAll(localServiceMap);
            }

            var20 = this.loadClassesFromResource(libDef, cl, "Interceptors.json").iterator();

            while(var20.hasNext()) {
               klass = (Class)var20.next();
               InterceptorDefinition def = InterceptorDefinitionExtractor.get().extract(libDef, klass);
               LOG.debug("Loaded interceptor '{}'", def.getKlass().getCanonicalName());
               localInterceptorList.add(def);
            }

            synchronized(this.interceptorList) {
               this.interceptorList.addAll(localInterceptorList);
            }

            var20 = this.loadClassesFromResource(libDef, cl, "Delegates.json").iterator();

            while(var20.hasNext()) {
               klass = (Class)var20.next();
               StageLibraryDelegateDefinitition def = StageLibraryDelegateDefinitionExtractor.get().extract(libDef, klass);
               key = this.createKey(libDef.getName(), def.getExportedInterface().getCanonicalName());
               LOG.debug("Loaded delegate '{}'", def.getKlass().getCanonicalName());
               localDelegateList.add(def);
               localDelegateMap.put(key, def);
            }

            synchronized(this.delegateList) {
               this.delegateList.addAll(localDelegateList);
            }

            synchronized(this.delegateMap) {
               this.delegateMap.putAll(localDelegateMap);
            }

            var20 = this.loadClassesFromResource(libDef, cl, "Connections.json").iterator();

            while(var20.hasNext()) {
               klass = (Class)var20.next();
               ConnectionDefinition def = ConnectionDefinitionExtractor.get().extract(libDef, klass);
               LOG.debug("Loaded connection '{}' from '{}'", def.getType(), libDef.getName());
               localConnectionList.add(def);
            }

            synchronized(this.connectionMap) {
               localConnectionList.forEach((connectionDefinition) -> {
                  ConnectionDefinition prevConnectionDefinition = (ConnectionDefinition)this.connectionMap.get(connectionDefinition.getType());
                  if (prevConnectionDefinition != null) {
                     if (prevConnectionDefinition.getVersion() > connectionDefinition.getVersion()) {
                        LOG.debug("Found connection version conflict for '{}' ({} vs {}), using {}", new Object[]{connectionDefinition.getType(), connectionDefinition.getVersion(), prevConnectionDefinition.getVersion(), prevConnectionDefinition.getVersion()});
                        this.connectionMap.put(connectionDefinition.getType(), connectionDefinition);
                     }
                  } else {
                     this.connectionMap.put(connectionDefinition.getType(), connectionDefinition);
                  }

               });
            }

            var20 = this.loadClassesFromResource(libDef, cl, "ConnectionVerifiers.json").iterator();

            while(var20.hasNext()) {
               klass = (Class)var20.next();
               ConnectionVerifierDefinition def = ConnectionVerifierDefinitionExtractor.get().extract(libDef, klass);
               LOG.debug("Loaded connection verifier: '{}' from '{}'", def.getVerifierType(), libDef.getName());
               localConnectionVerifierList.add(def);
            }

            synchronized(this.connectionVerifierMap) {
               localConnectionVerifierList.forEach((connectionVerifierDefinition) -> {
                  Set existingConnectionVerifierSet = (Set)this.connectionVerifierMap.computeIfAbsent(connectionVerifierDefinition.getVerifierType(), (k) -> {
                     return new HashSet();
                  });
                  existingConnectionVerifierSet.add(connectionVerifierDefinition);
               });
            }
         }
      } catch (ClassNotFoundException | IOException var54) {
         throw new RuntimeException(Utils.format("Could not load stages definition from '{}', {}", new Object[]{cl, var54.toString()}), var54);
      }
   }

   private List loadClassesFromResource(StageLibraryDefinition libDef, ClassLoader cl, String resourceName) throws IOException, ClassNotFoundException {
      Set dedup = new HashSet();
      List list = new ArrayList();
      Enumeration resources = cl.getResources(resourceName);

      while(resources.hasMoreElements()) {
         URL url = (URL)resources.nextElement();
         InputStream is = url.openStream();

         try {
            List plugins = (List)this.json.readValue(is, List.class);
            plugins = this.removeIgnoreStagesFromList(libDef, plugins);
            Iterator var10 = plugins.iterator();

            while(var10.hasNext()) {
               String className = (String)var10.next();
               if (dedup.contains(className)) {
                  throw new IllegalStateException(Utils.format("Library '{}' contains more than one definition for '{}'", new Object[]{libDef.getName(), className}));
               }

               dedup.add(className);
               list.add(cl.loadClass(className));
            }
         } catch (Throwable var13) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }
            }

            throw var13;
         }

         if (is != null) {
            is.close();
         }
      }

      return list;
   }

   @VisibleForTesting
   void validateStageVersions(List stageList) {
      boolean err = false;
      Map stageVersions = new HashMap();

      Object versions;
      for(Iterator var4 = stageList.iterator(); var4.hasNext(); err |= ((Set)versions).size() > 1) {
         StageDefinition stage = (StageDefinition)var4.next();
         versions = (Set)stageVersions.get(stage.getName());
         if (versions == null) {
            versions = new HashSet();
            stageVersions.put(stage.getName(), versions);
         }

         ((Set)versions).add(stage.getVersion());
      }

      if (err) {
         List errors = new ArrayList();
         Iterator var10 = stageVersions.entrySet().iterator();

         while(true) {
            Map.Entry entry;
            do {
               if (!var10.hasNext()) {
                  LOG.error("There cannot be 2 different versions of the same stage: {}", errors);
                  throw new RuntimeException(Utils.format("There cannot be 2 different versions of the same stage: {}", new Object[]{errors}));
               }

               entry = (Map.Entry)var10.next();
            } while(((Set)entry.getValue()).size() <= 1);

            Iterator var7 = stageList.iterator();

            while(var7.hasNext()) {
               StageDefinition stage = (StageDefinition)var7.next();
               if (stage.getName().equals(entry.getKey())) {
                  errors.add(Utils.format("Stage='{}' Version='{}' Library='{}'", new Object[]{stage.getName(), stage.getVersion(), stage.getLibrary()}));
               }
            }
         }
      }
   }

   @VisibleForTesting
   void validateServices(List stages, List services) {
      List errors = new ArrayList();
      Set duplicates = new HashSet();

      ServiceDefinition def;
      for(Iterator var5 = services.iterator(); var5.hasNext(); duplicates.add(def.getProvides())) {
         def = (ServiceDefinition)var5.next();
         if (duplicates.contains(def.getProvides())) {
            errors.add(Utils.format("Service {} have multiple implementations.", new Object[]{def.getProvides()}));
         }
      }

      if (!errors.isEmpty()) {
         throw new RuntimeException(Utils.format("Validate errors when loading services: {}", new Object[]{errors}));
      }
   }

   @VisibleForTesting
   void validateDelegates(List delegateList) {
      Set errors = new HashSet();
      Map delegatesPerStageLib = new HashMap();
      Iterator var4 = delegateList.iterator();

      while(var4.hasNext()) {
         StageLibraryDelegateDefinitition def = (StageLibraryDelegateDefinitition)var4.next();
         String name = def.getLibraryDefinition().getName();
         Set declaredDelegates = (Set)delegatesPerStageLib.computeIfAbsent(name, (n) -> {
            return new HashSet();
         });
         if (declaredDelegates.contains(def.getExportedInterface())) {
            errors.add(Utils.format("Stage library '{}' exports delegate for '{}' more then once", new Object[]{name, def.getExportedInterface().getCanonicalName()}));
         }

         declaredDelegates.add(def.getExportedInterface());
         if (!StageLibraryDelegateRuntime.supports(def.getExportedInterface())) {
            errors.add(Utils.format("Delegate interface {} is not supported by this runtime", new Object[]{def.getExportedInterface()}));
         }
      }

      if (!errors.isEmpty()) {
         throw new RuntimeException(Utils.format("Validate errors when loading delegates: {}", new Object[]{errors}));
      }
   }

   private String createKey(String library, String name) {
      return library + ":" + name;
   }

   public PipelineDefinition getPipeline() {
      return PipelineDefinition.getPipelineDef();
   }

   public PipelineFragmentDefinition getPipelineFragment() {
      return PipelineFragmentDefinition.getPipelineFragmentDef();
   }

   public PipelineRulesDefinition getPipelineRules() {
      return PipelineRulesDefinition.getPipelineRulesDef();
   }

   public List getStages() {
      try {
         return LocaleInContext.get() == null ? this.stageList : (List)this.localizedStageList.get(LocaleInContext.get());
      } catch (ExecutionException var2) {
         LOG.warn("Error loading locale '{}', {}", new Object[]{LocaleInContext.get(), var2.toString(), var2});
         return this.stageList;
      }
   }

   public List getLineagePublisherDefinitions() {
      return this.lineagePublisherDefinitions;
   }

   public LineagePublisherDefinition getLineagePublisherDefinition(String library, String name) {
      return (LineagePublisherDefinition)this.lineagePublisherDefinitionMap.get(this.createKey(library, name));
   }

   public List getCredentialStoreDefinitions() {
      return this.credentialStoreDefinitions;
   }

   public List getServiceDefinitions() {
      return this.serviceList;
   }

   public ServiceDefinition getServiceDefinition(Class serviceInterface, boolean forExecution) {
      ServiceDefinition serviceDefinition = (ServiceDefinition)this.serviceMap.get(serviceInterface);
      if (forExecution && serviceDefinition.isPrivateClassLoader()) {
         serviceDefinition = new ServiceDefinition(serviceDefinition, this.getStageClassLoader(serviceDefinition));
      }

      return serviceDefinition;
   }

   public List getInterceptorDefinitions() {
      return this.interceptorList;
   }

   public StageDefinition getStage(String library, String name, boolean forExecution) {
      StageDefinition def = (StageDefinition)this.stageMap.get(this.createKey(library, name));
      if (forExecution && def.isPrivateClassLoader()) {
         def = new StageDefinition(def, this.getStageClassLoader(def));
      }

      return def;
   }

   public Map getLibraryNameAliases() {
      return this.libraryNameAliases;
   }

   public Map getStageNameAliases() {
      return this.stageNameAliases;
   }

   public List getStageLibraryDelegateDefinitions() {
      return this.delegateList;
   }

   public StageLibraryDelegateDefinitition getStageLibraryDelegateDefinition(String stageLibrary, Class exportedInterface) {
      return (StageLibraryDelegateDefinitition)this.delegateMap.get(this.createKey(stageLibrary, exportedInterface.getCanonicalName()));
   }

   public List<StageLibraryDefinition> getLoadedStageLibraries() {
      return this.stageLibraries;
   }

   ClassLoader getStageClassLoader(PrivateClassLoaderDefinition stageDefinition) {
      ClassLoader cl = stageDefinition.getStageClassLoader();
      if (stageDefinition.isPrivateClassLoader()) {
         String key = this.getClassLoaderKey(cl);
         synchronized(this.privateClassLoaderPool) {
            try {
               cl = (ClassLoader)this.privateClassLoaderPool.borrowObject(key);
               LOG.debug("Got a private ClassLoader for '{}', for '{}', active private ClassLoaders='{}'", new Object[]{key, stageDefinition.getName(), this.privateClassLoaderPool.getNumActive()});
            } catch (Exception var12) {
               String msg = Utils.format("Could not get a private ClassLoader for '{}', for '{}', active private ClassLoaders='{}': {}", new Object[]{key, stageDefinition.getName(), this.privateClassLoaderPool.getNumActive(), var12.toString()});
               LOG.warn(msg, var12);
               throw new RuntimeException(msg, var12);
            } finally {
               this.updatePrivateClassLoaderPoolMetrics();
            }
         }
      }

      return cl;
   }

   public void releaseStageClassLoader(ClassLoader classLoader) {
      if (this.isPrivateClassLoader(classLoader)) {
         String key = this.getClassLoaderKey(classLoader);
         synchronized(this.privateClassLoaderPool) {
            if (this.privateClassLoaderPool.getNumActive() > 0) {
               try {
                  LOG.debug("Returning private ClassLoader for '{}'", key);
                  this.privateClassLoaderPool.returnObject(key, classLoader);
                  LOG.debug("Returned a private ClassLoader for '{}', active private ClassLoaders='{}'", key, this.privateClassLoaderPool.getNumActive());
               } catch (Exception var10) {
                  LOG.warn("Could not return a private ClassLoader for '{}', active private ClassLoaders='{}'", key, this.privateClassLoaderPool.getNumActive());
                  throw new RuntimeException(var10);
               } finally {
                  this.updatePrivateClassLoaderPoolMetrics();
               }
            }
         }
      }

   }

   public List getRepositoryManifestList() {
      if (this.repositoryManifestList == null && !Boolean.getBoolean("streamsets.cloud") && !this.usingCspDeployment) {
         Instant start = Instant.now();
         this.repositoryManifestList = new ArrayList();
         String repoLinkStr = this.configuration.get("package.manager.repository.links", "");
         String[] repoURLList = StageLibraryUtil.getRepoUrls(repoLinkStr, this.buildInfo.getVersion());
         List installedLibraries = new ArrayList();
         List additionalLibraries = new ArrayList();
         Map installedStagesMap = new HashMap();

         StageDefinition stageDefinition;
         Object stagesList;
         for(Iterator var7 = this.getStages().iterator(); var7.hasNext(); ((List)stagesList).add(new StageInfoJson(stageDefinition))) {
            stageDefinition = (StageDefinition)var7.next();
            if (installedStagesMap.containsKey(stageDefinition.getLibrary())) {
               stagesList = (List)installedStagesMap.get(stageDefinition.getLibrary());
            } else {
               stagesList = new ArrayList();
               installedStagesMap.put(stageDefinition.getLibrary(), stagesList);
            }
         }

         Map installedLibrariesMap = new HashMap();
         Iterator var19 = this.getLoadedStageLibraries().iterator();

         while(var19.hasNext()) {
            StageLibraryDefinition libDef = (StageLibraryDefinition)var19.next();
            installedLibrariesMap.put(libDef.getName() + "::" + libDef.getVersion(), true);
            installedLibraries.add(new StageLibraryManifestJson(libDef.getName(), libDef.getLabel(), (List)installedStagesMap.getOrDefault(libDef.getName(), Collections.emptyList()), true));
         }

         Set addedLibraryIds = new HashSet();
         String[] var22 = repoURLList;
         int var10 = repoURLList.length;

         for(int var11 = 0; var11 < var10; ++var11) {
            String repoUrl = var22[var11];
            if (!repoUrl.endsWith("/")) {
               repoUrl = repoUrl + "/";
            }

            RepositoryManifestJson repositoryManifestJson = StageLibraryUtil.getRepositoryManifestFile(repoUrl);
            if (repositoryManifestJson != null) {
               repositoryManifestJson.setRepoUrl(repoUrl);
               Iterator var14 = repositoryManifestJson.getStageLibraries().iterator();

               while(var14.hasNext()) {
                  StageLibrariesJson stageLibrariesJson = (StageLibrariesJson)var14.next();
                  String stageLibManifestUrl = repoUrl + stageLibrariesJson.getStagelibManifest();
                  StageLibraryManifestJson stageLibraryManifestJson = StageLibraryUtil.getStageLibraryManifestJson(stageLibManifestUrl);
                  if (stageLibraryManifestJson != null) {
                     stageLibraryManifestJson.setInstalled(installedLibrariesMap.containsKey(stageLibraryManifestJson.getStageLibId() + "::" + stageLibrariesJson.getStagelibVersion()));
                     stageLibraryManifestJson.setStageLibFile(repoUrl + stageLibraryManifestJson.getStageLibFile());
                     stageLibrariesJson.setStageLibraryManifest(stageLibraryManifestJson);
                     if (repoUrl.contains("/legacy/")) {
                        stageLibrariesJson.setLegacy(true);
                     }

                     addedLibraryIds.add(stageLibraryManifestJson.getStageLibId());
                  }
               }

               this.repositoryManifestList.add(repositoryManifestJson);
            }
         }

         List additionalList = new ArrayList();
         Iterator var23 = installedLibraries.iterator();

         while(var23.hasNext()) {
            StageLibraryManifestJson installedLibrary = (StageLibraryManifestJson)var23.next();
            if (!addedLibraryIds.contains(installedLibrary.getStageLibId())) {
               additionalLibraries.add(installedLibrary);
               StageLibrariesJson stageLibrariesJson = new StageLibrariesJson();
               stageLibrariesJson.setStageLibraryManifest(installedLibrary);
               additionalList.add(stageLibrariesJson);
            }
         }

         if (!additionalLibraries.isEmpty()) {
            RepositoryManifestJson additionalRepo = new RepositoryManifestJson();
            additionalRepo.setRepoUrl("additional");
            additionalRepo.setRepoLabel("additional");
            additionalRepo.setStageLibraries(additionalList);
            this.repositoryManifestList.add(additionalRepo);
         }

         Instant end = Instant.now();
         Duration timeElapsed = Duration.between(start, end);
         LOG.debug("Time taken for fetching repository manifest files : " + timeElapsed.getSeconds() + " seconds");
      }

      return this.repositoryManifestList;
   }

   public boolean isMultipleOriginSupported() {
      return false;
   }

   public List getLegacyStageLibs() {
      return ImmutableList.of("streamsets-datacollector-apache-kafka_0_10-lib", "streamsets-datacollector-apache-kafka_0_8_1-lib", "streamsets-datacollector-apache-kafka_0_8_2-lib", "streamsets-datacollector-apache-kafka_0_9-lib", "streamsets-datacollector-apache-kafka_0_11-lib", "streamsets-datacollector-apache-kudu_1_0-lib", "streamsets-datacollector-apache-kudu_1_1-lib", "streamsets-datacollector-apache-kudu_1_2-lib", "streamsets-datacollector-cdh-spark_2_1-lib", "streamsets-datacollector-cdh_5_2-lib", "streamsets-datacollector-cdh_5_3-lib", "streamsets-datacollector-cdh_5_4-lib", new String[]{"streamsets-datacollector-cdh_5_5-lib", "streamsets-datacollector-cdh_5_7-lib", "streamsets-datacollector-cdh_5_8-lib", "streamsets-datacollector-cdh_5_9-lib", "streamsets-datacollector-cdh_5_10-lib", "streamsets-datacollector-cdh_5_11-lib", "streamsets-datacollector-cdh_5_12-lib", "streamsets-datacollector-cdh_5_13-lib", "streamsets-datacollector-cdh_kafka_1_2-lib", "streamsets-datacollector-cdh_kafka_1_3-lib", "streamsets-datacollector-cdh_kafka_2_0-lib", "streamsets-datacollector-cdh_kafka_2_1-lib", "streamsets-datacollector-cdh_kafka_3_0-lib", "streamsets-datacollector-hdp_2_2-lib", "streamsets-datacollector-hdp_2_3-hive1-lib", "streamsets-datacollector-hdp_2_3-lib", "streamsets-datacollector-hdp_2_4-hive1-lib", "streamsets-datacollector-hdp_2_4-lib", "streamsets-datacollector-hdp_2_5-flume-lib", "streamsets-datacollector-hdp_2_5-lib", "streamsets-datacollector-hdp_2_6-lib", "streamsets-datacollector-hdp_2_6_1-hive1-lib", "streamsets-datacollector-hdp_2_6_2-hive1-lib", "streamsets-datacollector-hdp_2_6-hive2-lib", "streamsets-datacollector-hdp_2_6-flume-lib", "streamsets-datacollector-mapr_5_0-lib", "streamsets-datacollector-mapr_5_1-lib"});
   }

   public Map getEventDefinitions() {
      return this.eventDefinitionMap;
   }

   private void updatePrivateClassLoaderPoolMetrics() {
      ((AtomicInteger)this.gaugeMap.get("active")).set(this.privateClassLoaderPool.getNumActive());
      ((AtomicInteger)this.gaugeMap.get("idle")).set(this.privateClassLoaderPool.getNumIdle());
   }

   public StageLibraryDefinition getStageLibraryDefinition(String libraryName) {
      return (StageLibraryDefinition)this.stageLibraryMap.get(libraryName);
   }

   public Collection<ConnectionDefinition> getConnections() {
      return this.connectionMap.values();
   }

   public ConnectionDefinition getConnection(String type) {
      return (ConnectionDefinition)this.connectionMap.get(type);
   }

   public Set getConnectionVerifiers(String type) {
      return (Set)this.connectionVerifierMap.getOrDefault(type, Collections.emptySet());
   }

   public synchronized List getStageDefinitionMinimalList() {
      if (this.stageDefinitionMinimalList == null) {
         this.stageDefinitionMinimalList = new ArrayList();
         Iterator var1 = this.getStages().iterator();

         while(var1.hasNext()) {
            StageDefinition stageDefinition = (StageDefinition)var1.next();
            this.stageDefinitionMinimalList.add(new StageDefinitionMinimalJson(stageDefinition.getName(), String.valueOf(stageDefinition.getVersion()), stageDefinition.getLibrary(), stageDefinition.getLibraryLabel()));
         }
      }

      return this.stageDefinitionMinimalList;
   }

   private class ClassLoaderFactory extends BaseKeyedPooledObjectFactory<String, ClassLoader> {
      private final Map classLoaderMap = new HashMap();

      public ClassLoaderFactory(List classLoaders) {
         Iterator var3 = classLoaders.iterator();

         while(var3.hasNext()) {
            ClassLoader cl = (ClassLoader)var3.next();
            this.classLoaderMap.put(ClassLoaderStageLibraryTask.this.getClassLoaderKey(cl), cl);
         }

      }

      public ClassLoader create(String key) throws Exception {
         return ClassLoaderStageLibraryTask.this.duplicateClassLoader((ClassLoader)this.classLoaderMap.get(key));
      }

      public PooledObject wrap(ClassLoader value) {
         return new DefaultPooledObject(value);
      }
   }
}
