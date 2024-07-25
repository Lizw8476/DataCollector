package com.streamsets.datacollector.cluster;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.UnmodifiableIterator;
import com.streamsets.datacollector.config.CredentialStoreDefinition;
import com.streamsets.datacollector.config.InterceptorDefinition;
import com.streamsets.datacollector.config.LineagePublisherDefinition;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.ServiceDependencyDefinition;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.creation.PipelineBean;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.creation.StageBean;
import com.streamsets.datacollector.creation.StageLibraryDelegateCreator;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.lineage.LineagePublisherConstants;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.security.SecurityConfiguration;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.stagelibrary.StageLibraryUtils;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.datacollector.util.Configuration.FileRef;
import com.streamsets.lib.security.acl.AclDtoJsonMapper;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.delegate.exported.ClusterJob;
import com.streamsets.pipeline.api.impl.PipelineUtils;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseClusterProvider implements ClusterProvider {
   static final Pattern YARN_APPLICATION_ID_REGEX = Pattern.compile("\\s(application_[0-9]+_[0-9]+)(\\s|$)");
   static final Pattern NO_VALID_CREDENTIALS = Pattern.compile("(No valid credentials provided.*)");
   static final String CLUSTER_DPM_APP_TOKEN = "cluster-application-token.txt";
   public static final String CLUSTER_TYPE = "CLUSTER_TYPE";
   public static final String CLUSTER_TYPE_MAPREDUCE = "mr";
   public static final String CLUSTER_TYPE_YARN = "yarn";
   private static final String CLUSTER_MODE_JAR_BLACKLIST = "cluster.jar.blacklist.regex_";
   private static final String CONFIG_ADDITIONAL_CONFIGS_TO_REMOVE = "cluster.slave.configs.remove";
   private static final String[] SDC_CONFIGS_TO_ALWAYS_REMOVE = new String[]{RuntimeInfo.getBaseHttpUrlAttr("sdc"), "http.bindHost"};
   static final String CLUSTER_BOOTSTRAP_JAR_REGEX = "cluster.bootstrap.jar.regex_";
   static final Pattern CLUSTER_BOOTSTRAP_API_JAR_PATTERN = Pattern.compile("streamsets-datacollector-cluster-bootstrap-api-\\d+.*.jar$");
   static final Pattern BOOTSTRAP_MAIN_JAR_PATTERN = Pattern.compile("streamsets-datacollector-bootstrap-\\d+.*.jar$");
   static final Pattern CLUSTER_BOOTSTRAP_JAR_PATTERN = Pattern.compile("streamsets-datacollector-cluster-bootstrap-\\d+.*.jar$");
   private static final String ALL_STAGES = "*";
   private static final String TOPIC = "topic";
   public static final String SPARK_PROCESSOR_STAGE = "com.streamsets.pipeline.stage.processor.spark.SparkDProcessor";
   private static final String YARN_SPARK_APP_LOG_PATH = "${spark.yarn.app.container.log.dir}/sdc.log";
   private static final String YARN_MAPREDUCE_APP_LOG_PATH = "${yarn.app.container.log.dir}/sdc.log";
   private static final String BLOBSTORE_BASE_DIR = "blobstore";
   @VisibleForTesting
   static final Map executionModeToAppLogPath;
   private static final Logger LOG;
   private final RuntimeInfo runtimeInfo;
   @Nullable
   private final SecurityConfiguration securityConfiguration;
   private final Configuration configuration;
   private final Logger log = LoggerFactory.getLogger(this.getClass());
   private final StageLibraryTask stageLibraryTask;

   public BaseClusterProvider(RuntimeInfo runtimeInfo, @Nullable SecurityConfiguration securityConfiguration, Configuration conf, StageLibraryTask stageLibraryTask) {
      this.runtimeInfo = runtimeInfo;
      this.stageLibraryTask = stageLibraryTask;
      this.securityConfiguration = securityConfiguration;
      this.configuration = conf;
   }

   protected ClusterJob getClusterJobDelegator(PipelineConfiguration pipelineConfiguration) {
      PipelineBean pipelineBean = PipelineBeanCreator.get().create(false, this.stageLibraryTask, pipelineConfiguration, null, null, null, new ArrayList());
      StageConfiguration stageConf = pipelineBean.getOrigin().getConfiguration();
      StageDefinition stageDef = this.stageLibraryTask.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
      return (ClusterJob)StageLibraryDelegateCreator.get().createAndInitialize(this.stageLibraryTask, this.configuration, stageDef.getLibrary(), ClusterJob.class);
   }

   protected RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   public SecurityConfiguration getSecurityConfiguration() {
      return this.securityConfiguration;
   }

   public Configuration getConfiguration() {
      return this.configuration;
   }

   protected boolean isIsTraceEnabled() {
      return this.getLog().isTraceEnabled();
   }

   protected Logger getLog() {
      return this.log;
   }

   protected static String errorString(String template, Object... args) {
      return Utils.format("ERROR: " + template, args);
   }

   @VisibleForTesting
   void rewriteProperties(File sdcPropertiesFile, List additionalPropFiles, File etcStagingDir, Map sourceConfigs, Map sourceInfo, String clusterToken) throws IOException {
      InputStream sdcInStream = null;
      OutputStream sdcOutStream = null;
      Properties sdcProperties = new Properties();

      try {
         sdcInStream = new FileInputStream(sdcPropertiesFile);
         sdcProperties.load(sdcInStream);
         Iterator var10 = additionalPropFiles.iterator();

         while(var10.hasNext()) {
            File propFiles = (File)var10.next();
            sdcInStream = new FileInputStream(propFiles);
            sdcProperties.load(sdcInStream);
         }

         this.copyDpmTokenIfRequired(sdcProperties, etcStagingDir);
         sdcProperties.setProperty("pipeline.execution.mode", ExecutionMode.SLAVE.name());
         sdcProperties.setProperty("http.realm.file.permission.check", "false");
         String[] var18 = SDC_CONFIGS_TO_ALWAYS_REMOVE;
         int var20 = var18.length;

         int var12;
         for(var12 = 0; var12 < var20; ++var12) {
            String property = var18[var12];
            sdcProperties.remove(property);
         }

         String propertiesToRemove = sdcProperties.getProperty("cluster.slave.configs.remove");
         if (propertiesToRemove != null) {
            String[] var21 = propertiesToRemove.split(",");
            var12 = var21.length;

            for(int var23 = 0; var23 < var12; ++var23) {
               String property = var21[var23];
               sdcProperties.remove(property);
            }
         }

         if (this.runtimeInfo != null) {
            if (this.runtimeInfo.getSSLContext() != null) {
               sdcProperties.setProperty("http.port", "-1");
               sdcProperties.setProperty("https.port", "0");
            } else {
               sdcProperties.setProperty("http.port", "0");
               sdcProperties.setProperty("https.port", "-1");
            }

            String id = String.valueOf(this.runtimeInfo.getId());
            sdcProperties.setProperty("sdc.id", id);
            sdcProperties.setProperty("pipeline.cluster.token", clusterToken);
            sdcProperties.setProperty("callback.server.url", this.runtimeInfo.getClusterCallbackURL());
         }

         this.addClusterConfigs(sourceConfigs, sdcProperties);
         this.addClusterConfigs(sourceInfo, sdcProperties);
         sdcOutStream = new FileOutputStream(sdcPropertiesFile);
         sdcProperties.store(sdcOutStream, null);
         this.getLog().debug("sourceConfigs = {}", sourceConfigs);
         this.getLog().debug("sourceInfo = {}", sourceInfo);
         this.getLog().debug("sdcProperties = {}", sdcProperties);
         sdcOutStream.flush();
         sdcOutStream.close();
      } finally {
         if (sdcInStream != null) {
            IOUtils.closeQuietly(sdcInStream);
         }

         if (sdcOutStream != null) {
            IOUtils.closeQuietly(sdcOutStream);
         }

      }

   }

   private void addClusterConfigs(Map configs, Properties properties) {
      Iterator var3 = configs.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         properties.setProperty((String)entry.getKey(), (String)entry.getValue());
      }

   }

   private static File getBootstrapClusterJar(File bootstrapDir, Pattern pattern) {
      File clusterBootstrapDir = new File(bootstrapDir, "cluster");
      return getBootstrapJar(clusterBootstrapDir, pattern);
   }

   private static File getBootstrapMainJar(File bootstrapDir, Pattern pattern) {
      File bootstrapMainDir = new File(bootstrapDir, "main");
      return getBootstrapJar(bootstrapMainDir, pattern);
   }

   private static File getBootstrapJar(File bootstrapDir, final Pattern pattern) {
      Utils.checkState(bootstrapDir.isDirectory(), Utils.format("SDC bootstrap cluster lib does not exist: {}", new Object[]{bootstrapDir}));
      File[] candidates = bootstrapDir.listFiles(new FileFilter() {
         public boolean accept(File candidate) {
            return pattern.matcher(candidate.getName()).matches();
         }
      });
      Utils.checkState(candidates != null, Utils.format("Did not find jar matching {} in {}", new Object[]{pattern, bootstrapDir}));
      Utils.checkState(candidates.length == 1, Utils.format("Did not find exactly one bootstrap jar: {}", new Object[]{Arrays.toString(candidates)}));
      return candidates[0];
   }

   static File createDirectoryClone(File srcDir, String dirName, File tempDir) throws IOException {
      File tempSrcDir = new File(tempDir, dirName);
      FileUtils.deleteQuietly(tempSrcDir);
      Utils.checkState(tempSrcDir.mkdir(), Utils.formatL("Could not create {}", new Object[]{tempSrcDir}));
      doCopyDirectory(srcDir, tempSrcDir);
      return tempSrcDir;
   }

   public static void doCopyDirectory(File srcDir, File destDir) throws IOException {
      File[] srcFiles = srcDir.listFiles();
      if (srcFiles == null) {
         throw new IOException("Failed to list contents of " + srcDir);
      } else {
         if (destDir.exists()) {
            if (!destDir.isDirectory()) {
               throw new IOException("Destination '" + destDir + "' exists but is not a directory");
            }
         } else if (!destDir.mkdirs() && !destDir.isDirectory()) {
            throw new IOException("Destination '" + destDir + "' directory cannot be created");
         }

         if (!destDir.canWrite()) {
            throw new IOException("Destination '" + destDir + "' cannot be written to");
         } else {
            File[] var3 = srcFiles;
            int var4 = srcFiles.length;

            for(int var5 = 0; var5 < var4; ++var5) {
               File srcFile = var3[var5];
               File dstFile = new File(destDir, srcFile.getName());
               if (srcFile.canRead()) {
                  if (srcFile.isDirectory()) {
                     doCopyDirectory(srcFile, dstFile);
                  } else {
                     InputStream in = new FileInputStream(srcFile);

                     try {
                        OutputStream out = new FileOutputStream(dstFile);

                        try {
                           IOUtils.copy(in, out);
                        } catch (Throwable var14) {
                           try {
                              out.close();
                           } catch (Throwable var13) {
                              var14.addSuppressed(var13);
                           }

                           throw var14;
                        }

                        out.close();
                     } catch (Throwable var15) {
                        try {
                           in.close();
                        } catch (Throwable var12) {
                           var15.addSuppressed(var12);
                        }

                        throw var15;
                     }

                     in.close();
                  }
               }
            }

         }
      }
   }

   static boolean exclude(List blacklist, String name) {
      Iterator var2 = blacklist.iterator();

      while(var2.hasNext()) {
         String pattern = (String)var2.next();
         if (Pattern.compile(pattern).matcher(name).find()) {
            return true;
         }

         if (LOG.isTraceEnabled()) {
            LOG.trace("Pattern '{}' does not match '{}'", pattern, name);
         }
      }

      return false;
   }

   @VisibleForTesting
   static Properties readDataCollectorProperties(ClassLoader cl) throws IOException {
      Properties properties;
      for(properties = new Properties(); cl != null; cl = cl.getParent()) {
         Enumeration urls = cl.getResources("data-collector-library.properties");
         if (urls != null) {
            while(urls.hasMoreElements()) {
               URL url = (URL)urls.nextElement();
               LOG.trace("Loading data collector library properties: {}", url);
               InputStream inputStream = url.openStream();

               try {
                  properties.load(inputStream);
               } catch (Throwable var8) {
                  if (inputStream != null) {
                     try {
                        inputStream.close();
                     } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                     }
                  }

                  throw var8;
               }

               if (inputStream != null) {
                  inputStream.close();
               }
            }
         }
      }

      LOG.trace("Final properties: {} ", properties);
      return properties;
   }

   private List findJars(String name, URLClassLoader cl, @Nullable String stageClazzName) throws IOException {
      Properties properties = readDataCollectorProperties(cl);
      List blacklist = new ArrayList();
      Iterator var6 = properties.entrySet().iterator();

      while(true) {
         while(var6.hasNext()) {
            Map.Entry entry = (Map.Entry)var6.next();
            String key = (String)entry.getKey();
            String value;
            if (stageClazzName != null && key.equals("cluster.jar.blacklist.regex_" + stageClazzName)) {
               value = (String)entry.getValue();
               blacklist.addAll(Splitter.on(",").trimResults().omitEmptyStrings().splitToList(value));
            } else if (key.equals("cluster.jar.blacklist.regex_*")) {
               value = (String)entry.getValue();
               blacklist.addAll(Splitter.on(",").trimResults().omitEmptyStrings().splitToList(value));
            }
         }

         if (this.isIsTraceEnabled()) {
            this.getLog().trace("Blacklist for '{}': '{}'", name, blacklist);
         }

         List urls = new ArrayList();
         URL[] var12 = cl.getURLs();
         int var13 = var12.length;

         for(int var14 = 0; var14 < var13; ++var14) {
            URL url = var12[var14];
            if (blacklist.isEmpty()) {
               urls.add(url);
            } else if (exclude(blacklist, FilenameUtils.getName(url.getPath()))) {
               this.getLog().trace("Skipping '{}' for '{}' due to '{}'", new Object[]{url, name, blacklist});
            } else {
               urls.add(url);
            }
         }

         return urls;
      }
   }

   public ApplicationState startPipeline(File outputDir, Map sourceInfo, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean, StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, File etcDir, File resourcesDir, File staticWebDir, File bootstrapDir, URLClassLoader apiCL, URLClassLoader containerCL, long timeToWaitForFailure, RuleDefinitions ruleDefinitions, Acl acl, InterceptorCreatorContextBuilder interceptorCreatorContextBuilder, List blobStoreResources, String user) throws IOException, TimeoutException, StageException {
      File stagingDir = new File(outputDir, "staging");
      if (stagingDir.mkdirs() && stagingDir.isDirectory()) {
         ApplicationState var25;
         try {
            var25 = this.startPipelineInternal(outputDir, sourceInfo, pipelineConfiguration, pipelineConfigBean, stageLibrary, credentialStoresTask, etcDir, resourcesDir, staticWebDir, bootstrapDir, apiCL, containerCL, timeToWaitForFailure, stagingDir, ruleDefinitions, acl, interceptorCreatorContextBuilder, blobStoreResources, user);
         } finally {
            if (!Boolean.getBoolean("sdc.testing-mode") && !FileUtils.deleteQuietly(stagingDir)) {
               this.getLog().warn("Unable to cleanup: {}", stagingDir);
            }

         }

         return var25;
      } else {
         String msg = Utils.format("Could not create staging directory: {}", new Object[]{stagingDir});
         throw new IllegalStateException(msg);
      }
   }

   private List getLog4jConfig(ExecutionMode executionMode, String clusterLog4jFile) throws IOException {
      List log4jConfigs;
      if (Boolean.valueOf(this.configuration.get("cluster.pipelines.logging.to.stderr", "true"))) {
         log4jConfigs = ClusterLogConfigUtils.getLogContent(this.runtimeInfo, clusterLog4jFile);
      } else {
         log4jConfigs = ClusterLogConfigUtils.getLog4jConfigAndAddAppender(this.runtimeInfo, (String)executionModeToAppLogPath.get(executionMode));
      }

      return log4jConfigs;
   }

   private ApplicationState startPipelineInternal(File outputDir, Map sourceInfo, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean, StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, File etcDir, File resourcesDir, File staticWebDir, File bootstrapDir, URLClassLoader apiCL, URLClassLoader containerCL, long timeToWaitForFailure, File stagingDir, RuleDefinitions ruleDefinitions, Acl acl, InterceptorCreatorContextBuilder interceptorCreatorContextBuilder, List blobStoreResources, String user) throws IOException, TimeoutException, StageException {
      Map streamsetsLibsCl = new HashMap();
      Map userLibsCL = new HashMap();
      Map sourceConfigs = new HashMap();
      ImmutableList.Builder pipelineConfigurations = ImmutableList.builder();
      String clusterToken = UUID.randomUUID().toString();
      Set jarsToShip = new LinkedHashSet();
      List errors = new ArrayList();
      HashMap connections = new HashMap();
      PipelineBean pipelineBean = PipelineBeanCreator.get().create(false, stageLibrary, pipelineConfiguration, interceptorCreatorContextBuilder, user, connections, errors);
      if (!errors.isEmpty()) {
         String msg = Utils.format("Found '{}' configuration errors: {}", new Object[]{errors.size(), errors});
         throw new IllegalStateException(msg);
      } else {
         pipelineConfigurations.add(pipelineBean.getErrorStage().getConfiguration());
         StageBean statsStage = pipelineBean.getStatsAggregatorStage();
         if (statsStage != null) {
            pipelineConfigurations.add(statsStage.getConfiguration());
         }

         pipelineConfigurations.add(pipelineBean.getOrigin().getConfiguration());
         Iterator var31 = pipelineBean.getPipelineStageBeans().getStages().iterator();

         while(var31.hasNext()) {
            StageBean stageBean = (StageBean)var31.next();
            pipelineConfigurations.add(stageBean.getConfiguration());
         }

         ExecutionMode executionMode = ExecutionMode.STANDALONE;
         UnmodifiableIterator var64 = pipelineConfigurations.build().iterator();

         Iterator var35;
         File log4jProperties;
         InputStream clusterLog4jProperties;
         File sdcPropertiesFile;
         File bootstrapJar;
         while(var64.hasNext()) {
            StageConfiguration stageConf = (StageConfiguration)var64.next();
            StageDefinition stageDef = stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
            if (stageConf.getInputLanes().isEmpty()) {
               var35 = stageConf.getConfiguration().iterator();

               while(var35.hasNext()) {
                  Config conf = (Config)var35.next();
                  if (conf.getValue() != null) {
                     Object value = conf.getValue();
                     if (value instanceof List) {
                        List values = (List)value;
                        if (values.isEmpty()) {
                           this.getLog().debug("Conf value for " + conf.getName() + " is empty");
                        } else {
                           Object first = values.get(0);
                           if (this.canCastToString(first)) {
                              sourceConfigs.put(conf.getName(), Joiner.on(",").join(values));
                           } else if (first instanceof Map) {
                              this.addToSourceConfigs(sourceConfigs, values);
                           } else {
                              this.getLog().info("List is of type '{}' which cannot be converted to property value.", first.getClass().getName());
                           }
                        }
                     } else if (this.canCastToString(conf.getValue())) {
                        sourceConfigs.put(conf.getName(), String.valueOf(value));
                     } else if (value instanceof Enum) {
                        value = ((Enum)value).name();
                        sourceConfigs.put(conf.getName(), String.valueOf(value));
                     } else {
                        this.getLog().warn("Conf value is of unknown type " + conf.getValue());
                     }
                  }
               }

               executionMode = PipelineBeanCreator.get().getExecutionMode(pipelineConfiguration, new ArrayList());

               List<String> libJarsRegex = stageDef.getLibJarsRegex();
               if (!libJarsRegex.isEmpty()) {
                  for (URL jarUrl : ((URLClassLoader) stageDef.getStageClassLoader()).getURLs()) {
                     File jarFile = new File(jarUrl.getPath());
                     for (String libJar : libJarsRegex) {
                        Pattern pattern = Pattern.compile(libJar);
                        Matcher matcher = pattern.matcher(jarFile.getName());
                        if (matcher.matches()) {
                           jarsToShip.add(jarFile.getAbsolutePath());
                        }
                     }
                  }
               }
            }

            this.extractClassLoaderInfo(streamsetsLibsCl, userLibsCL, stageDef.getStageClassLoader(), stageDef.getClassName());
            if (stageDef.getClassName().equals("com.streamsets.pipeline.stage.processor.spark.SparkDProcessor")) {
               this.getLog().info("Spark processor found in pipeline, adding to spark-submit");
               sdcPropertiesFile = new File(System.getenv("STREAMSETS_LIBRARIES_EXTRA_DIR"));
               this.getLog().info("Found extras dir: " + sdcPropertiesFile.toString());
               bootstrapJar = new File(sdcPropertiesFile.toString() + "/" + stageConf.getLibrary() + "/lib");
               this.getLog().info("StageLib Extras dir: " + bootstrapJar.toString());
               File[] extraJarsForStageLib = bootstrapJar.listFiles();
               if (extraJarsForStageLib != null) {
                  Stream var10000 = Arrays.stream(extraJarsForStageLib).map(File::toString);
                  Objects.requireNonNull(jarsToShip);
                  var10000.forEach(jarsToShip::add);
               }

               this.addJarsToJarsList((URLClassLoader)stageDef.getStageClassLoader(), jarsToShip, "streamsets-datacollector-spark-api-[0-9]+.*");
            }
         }

         Iterator var65 = credentialStoresTask.getConfiguredStoreDefinititions().iterator();

         while(var65.hasNext()) {
            CredentialStoreDefinition credentialStoreDefinition = (CredentialStoreDefinition)var65.next();
            this.getLog().info("Adding Credential store stage library for: {}", credentialStoreDefinition.getName());
            this.extractClassLoaderInfo(streamsetsLibsCl, userLibsCL, credentialStoreDefinition.getStageLibraryDefinition().getClassLoader(), credentialStoreDefinition.getStoreClass().getName());
         }

         var65 = stageLibrary.getStages().iterator();

         while(true) {
            StageDefinition stageDef;
            String msg;
            do {
               if (!var65.hasNext()) {
                  var65 = stageLibrary.getInterceptorDefinitions().iterator();

                  while(var65.hasNext()) {
                     InterceptorDefinition interceptor = (InterceptorDefinition)var65.next();
                     this.getLog().debug("Adding interceptor {} for stage {} ", interceptor.getName(), interceptor.getLibraryDefinition().getName());
                     this.extractClassLoaderInfo(streamsetsLibsCl, userLibsCL, interceptor.getClassLoader(), interceptor.getName());
                  }

                  if (this.configuration != null && this.configuration.hasName("lineage.publishers")) {
                     String confDefName = LineagePublisherConstants.configDef(this.configuration.get("lineage.publishers", null));
                     String lineagePublisherDef = this.configuration.get(confDefName, null);
                     if (lineagePublisherDef != null) {
                        String[] configDef = lineagePublisherDef.split("::");
                        LineagePublisherDefinition def = stageLibrary.getLineagePublisherDefinition(configDef[0], configDef[1]);
                        this.getLog().debug("Adding Lineage Publisher {}:{}", def.getClassLoader(), def.getKlass().getName());
                        this.extractClassLoaderInfo(streamsetsLibsCl, userLibsCL, def.getClassLoader(), def.getKlass().getName());
                     }
                  }

                  if (executionMode == ExecutionMode.CLUSTER_YARN_STREAMING) {
                     this.getLog().info("Execution Mode is CLUSTER_STREAMING. Adding container jar and API jar to spark-submit");
                     this.addJarsToJarsList(containerCL, jarsToShip, "streamsets-datacollector-container-[0-9]+.*");
                     this.addJarsToJarsList(containerCL, jarsToShip, "streamsets-datacollector-common-[0-9]+.*");
                     this.addJarsToJarsList(apiCL, jarsToShip, "streamsets-datacollector-api-[0-9]+.*");
                  }

                  this.getLog().info("stagingDir = '{}'", stagingDir);
                  this.getLog().info("bootstrapDir = '{}'", bootstrapDir);
                  this.getLog().info("etcDir = '{}'", etcDir);
                  this.getLog().info("resourcesDir = '{}'", resourcesDir);
                  this.getLog().info("staticWebDir = '{}'", staticWebDir);
                  Utils.checkState(staticWebDir.isDirectory(), Utils.format("Expected '{}' to be a directory", new Object[]{staticWebDir}));
                  File libsTarGz = new File(stagingDir, "libs.tar.gz");

                  try {
                     TarFileCreator.createLibsTarGz(this.findJars("api", apiCL, null), this.findJars("container", containerCL, null), streamsetsLibsCl, userLibsCL, staticWebDir, libsTarGz);
                  } catch (Exception var58) {
                     msg = errorString("Serializing classpath: '{}'", var58);
                     throw new RuntimeException(msg, var58);
                  }

                  File resourcesTarGz = new File(stagingDir, "resources.tar.gz");

                  try {
                     resourcesDir = createDirectoryClone(resourcesDir, "resources", stagingDir);
                     TarFileCreator.createTarGz(resourcesDir, resourcesTarGz);
                  } catch (Exception var57) {
                     msg = errorString("Serializing resources directory: '{}': {}", resourcesDir.getName(), var57);
                     throw new RuntimeException(msg, var57);
                  }

                  File etcTarGz = new File(stagingDir, "etc.tar.gz");
                  bootstrapJar = getBootstrapMainJar(bootstrapDir, BOOTSTRAP_MAIN_JAR_PATTERN);
                  Pattern clusterBootstrapJarFile = this.findClusterBootstrapJar(executionMode, pipelineConfiguration, stageLibrary);
                  File clusterBootstrapJar = getBootstrapClusterJar(bootstrapDir, clusterBootstrapJarFile);
                  String clusterBootstrapApiJar = getBootstrapClusterJar(bootstrapDir, CLUSTER_BOOTSTRAP_API_JAR_PATTERN).getAbsolutePath();
                  if (executionMode == ExecutionMode.CLUSTER_YARN_STREAMING) {
                     jarsToShip.add(clusterBootstrapJar.getAbsolutePath());
                  }

                  String pipelineName;
                  try {
                     etcDir = createDirectoryClone(etcDir, "etc", stagingDir);
                     PipelineInfo pipelineInfo = (PipelineInfo)Utils.checkNotNull(pipelineConfiguration.getInfo(), "Pipeline Info");
                     pipelineName = pipelineInfo.getPipelineId();
                     File rootDataDir = new File(etcDir, "data");
                     File pipelineBaseDir = new File(rootDataDir, "pipelines");
                     File pipelineDir = new File(pipelineBaseDir, PipelineUtils.escapedPipelineName(pipelineName));
                     if (!pipelineDir.exists() && !pipelineDir.mkdirs()) {
                        throw new RuntimeException("Failed to create pipeline directory " + pipelineDir.getPath());
                     }

                     File pipelineRunInfoDir = new File(new File(new File(rootDataDir, "runInfo"), PipelineUtils.escapedPipelineName(pipelineName)), "0");
                     if (!pipelineRunInfoDir.mkdirs()) {
                        throw new RuntimeException(Utils.format("Failed to create pipeline directory: '{}'", new Object[]{pipelineRunInfoDir.getPath()}));
                     }

                     File pipelineFile = new File(pipelineDir, "pipeline.json");
                     ObjectMapperFactory.getOneLine().writeValue(pipelineFile, BeanHelper.wrapPipelineConfiguration(pipelineConfiguration));
                     File infoFile = new File(pipelineDir, "info.json");
                     ObjectMapperFactory.getOneLine().writeValue(infoFile, BeanHelper.wrapPipelineInfo(pipelineInfo));
                     Utils.checkNotNull(ruleDefinitions, "ruleDefinitions");
                     File rulesFile = new File(pipelineDir, "rules.json");
                     ObjectMapperFactory.getOneLine().writeValue(rulesFile, BeanHelper.wrapRuleDefinitions(ruleDefinitions));
                     if (null != acl) {
                        File aclFile = new File(pipelineDir, "acl.json");
                        ObjectMapperFactory.getOneLine().writeValue(aclFile, AclDtoJsonMapper.INSTANCE.toAclJson(acl));
                     }

                     this.copyBlobstore(blobStoreResources, rootDataDir, pipelineDir);
                     sdcPropertiesFile = new File(etcDir, "sdc.properties");
                     List additionalPropFiles = new LinkedList();
                     if (this.runtimeInfo.isDPMEnabled()) {
                        File schPropertiesFile = new File(this.runtimeInfo.getDataDir(), "control-hub-pushed.properties");
                        if (schPropertiesFile.exists()) {
                           additionalPropFiles.add(schPropertiesFile);
                        }
                     }

                     this.rewriteProperties(sdcPropertiesFile, additionalPropFiles, etcDir, sourceConfigs, sourceInfo, clusterToken);
                     TarFileCreator.createTarGz(etcDir, etcTarGz);
                  } catch (RuntimeException | IOException var61) {
                     pipelineName = errorString("Error while preparing for cluster job submission: {}", var61);
                     throw new RuntimeException(pipelineName, var61);
                  }

                  log4jProperties = new File(stagingDir, "log4j.properties");
                  clusterLog4jProperties = null;

                  try {
                     List lines = null;
                     if (executionMode == ExecutionMode.CLUSTER_BATCH) {
                        lines = this.getLog4jConfig(executionMode, "/cluster-mr-log4j.properties");
                     } else if (executionMode == ExecutionMode.CLUSTER_YARN_STREAMING) {
                        lines = this.getLog4jConfig(executionMode, "/cluster-spark-log4j.properties");
                     }

                     if (lines != null) {
                        Files.write(log4jProperties.toPath(), lines, Charset.defaultCharset());
                     }
                  } catch (IOException var59) {
                     msg = errorString("copying log4j configuration: {}", var59);
                     throw new RuntimeException(msg, var59);
                  } finally {
                     if (clusterLog4jProperties != null) {
                        IOUtils.closeQuietly(clusterLog4jProperties);
                     }

                  }

                  return this.startPipelineExecute(outputDir, sourceInfo, pipelineConfiguration, pipelineConfigBean, timeToWaitForFailure, stagingDir, clusterToken, clusterBootstrapJar, bootstrapJar, jarsToShip, libsTarGz, resourcesTarGz, etcTarGz, sdcPropertiesFile, log4jProperties, clusterBootstrapApiJar, user, errors);
               }

               stageDef = (StageDefinition)var65.next();
               msg = stageDef.getLibrary();
            } while(!streamsetsLibsCl.containsKey(msg) && !userLibsCL.containsKey(msg));

            var35 = stageDef.getServices().iterator();

            while(var35.hasNext()) {
               ServiceDependencyDefinition serviceDep = (ServiceDependencyDefinition)var35.next();
               ServiceDefinition serviceDef = stageLibrary.getServiceDefinition(serviceDep.getServiceClass(), false);
               this.getLog().debug("Adding service {} for stage {}", serviceDef.getClassName(), stageDef.getName());
               this.extractClassLoaderInfo(streamsetsLibsCl, userLibsCL, serviceDef.getStageClassLoader(), serviceDef.getClassName());
            }
         }
      }
   }

   private void copyBlobstore(List blobStoreResources, File rootDataDir, File pipelineDir) throws IOException {
      if (blobStoreResources != null) {
         File blobstoreDir = new File(this.runtimeInfo.getDataDir(), "blobstore");
         File stagingBlobstoreDir = new File(rootDataDir, "blobstore");
         if (!stagingBlobstoreDir.exists() && !stagingBlobstoreDir.mkdirs()) {
            throw new RuntimeException("Failed to create blobstore directory: " + pipelineDir.getPath());
         } else {
            Iterator var6 = blobStoreResources.iterator();

            while(var6.hasNext()) {
               String blobstoreFile = (String)var6.next();
               File srcFile = new File(blobstoreDir, blobstoreFile);
               if (srcFile.exists()) {
                  File dstFile = new File(stagingBlobstoreDir, srcFile.getName());
                  if (srcFile.canRead()) {
                     InputStream in = new FileInputStream(srcFile);

                     try {
                        OutputStream out = new FileOutputStream(dstFile);

                        try {
                           IOUtils.copy(in, out);
                        } catch (Throwable var16) {
                           try {
                              out.close();
                           } catch (Throwable var15) {
                              var16.addSuppressed(var15);
                           }

                           throw var16;
                        }

                        out.close();
                     } catch (Throwable var17) {
                        try {
                           in.close();
                        } catch (Throwable var14) {
                           var17.addSuppressed(var14);
                        }

                        throw var17;
                     }

                     in.close();
                  }
               }
            }

         }
      }
   }

   protected abstract ApplicationState startPipelineExecute(File var1, Map var2, PipelineConfiguration var3, PipelineConfigBean var4, long var5, File var7, String var8, File var9, File var10, Set<String> var11, File var12, File var13, File var14, File var15, File var16, String var17, String var18, List var19) throws IOException, StageException;

   private void extractClassLoaderInfo(Map streamsetsLibsCl, Map userLibsCL, ClassLoader cl, String mainClass) throws IOException {
      String type = StageLibraryUtils.getLibraryType(cl);
      String name = StageLibraryUtils.getLibraryName(cl);
      if ("streamsets-libs".equals(type)) {
         streamsetsLibsCl.put(name, this.findJars(name, (URLClassLoader)cl, mainClass));
      } else {
         userLibsCL.put(name, this.findJars(name, (URLClassLoader)cl, mainClass));
      }

   }

   private void addJarsToJarsList(URLClassLoader cl, Set jarsToShip, String regex) {
      jarsToShip.addAll(this.getFilesInCL(cl, regex));
   }

   private List getFilesInCL(URLClassLoader cl, String regex) {
      List files = new ArrayList();
      URL[] var4 = cl.getURLs();
      int var5 = var4.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         URL url = var4[var6];
         File jar = new File(url.getPath());
         if (jar.getName().matches(regex)) {
            this.getLog().info(Utils.format("Adding {} to ship.", new Object[]{url.getPath()}));
            files.add(jar.getAbsolutePath());
         }
      }

      return files;
   }

   @VisibleForTesting
   void copyDpmTokenIfRequired(Properties sdcProps, File etcStagingDir) throws IOException {
      String configFiles = sdcProps.getProperty("config.includes");
      if (configFiles != null) {
         Iterator var4 = Splitter.on(",").trimResults().omitEmptyStrings().split(configFiles).iterator();

         FileReader reader;
         while(true) {
            if (!var4.hasNext()) {
               return;
            }

            String include = (String)var4.next();
            File file = new File(etcStagingDir, include);
            reader = new FileReader(file);

            try {
               Properties includesDpmProps = new Properties();
               includesDpmProps.load(reader);
               if (this.copyDpmTokenIfEnabled(includesDpmProps, etcStagingDir, include)) {
                  break;
               }
            } catch (Throwable var11) {
               try {
                  reader.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }

               throw var11;
            }

            reader.close();
         }

         reader.close();
      } else {
         this.copyDpmTokenIfEnabled(sdcProps, etcStagingDir, null);
      }

   }

   private boolean copyDpmTokenIfEnabled(Properties props, File etcStagingDir, String include) throws IOException {
      Object isDPMEnabled = props.get("dpm.enabled");
      if (isDPMEnabled != null && Boolean.parseBoolean(((String)isDPMEnabled).trim())) {
         this.copyDpmTokenIfAbsolute(props, etcStagingDir);
         if (include != null) {
            OutputStream outputStream = new FileOutputStream(new File(etcStagingDir, include));

            try {
               props.store(outputStream, null);
            } catch (Throwable var9) {
               try {
                  outputStream.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }

               throw var9;
            }

            outputStream.close();
         }

         return true;
      } else {
         return false;
      }
   }

   private void copyDpmTokenIfAbsolute(Properties includesDpmProps, File etcStagingDir) throws IOException {
      String dpmTokenFile = includesDpmProps.getProperty("dpm.appAuthToken");
      String tokenFile = FileRef.getUnresolvedValueWithoutDelimiter(dpmTokenFile, "${file(", ")}", "@");
      if (Paths.get(tokenFile).isAbsolute()) {
         this.getLog().info("Copying application token from absolute location {} to etc's staging dir: {}", tokenFile, etcStagingDir);
         InputStream inStream = new FileInputStream(tokenFile);

         try {
            OutputStream out = new FileOutputStream(new File(etcStagingDir, "cluster-application-token.txt"));

            try {
               IOUtils.copy(inStream, out);
            } catch (Throwable var11) {
               try {
                  out.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }

               throw var11;
            }

            out.close();
         } catch (Throwable var12) {
            try {
               inStream.close();
            } catch (Throwable var9) {
               var12.addSuppressed(var9);
            }

            throw var12;
         }

         inStream.close();
         includesDpmProps.setProperty("dpm.appAuthToken", "@cluster-application-token.txt@");
      }

   }

   @VisibleForTesting
   Pattern findClusterBootstrapJar(ExecutionMode executionMode, PipelineConfiguration pipelineConf, StageLibraryTask stageLibraryTask) throws IOException {
      StageConfiguration stageConf = PipelineConfigurationUtil.getSourceStageConf(pipelineConf);
      StageDefinition stageDefinition = stageLibraryTask.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
      ClassLoader stageClassLoader = stageDefinition.getStageClassLoader();
      Properties dataCollectorProps = readDataCollectorProperties(stageClassLoader);
      Iterator var8 = dataCollectorProps.entrySet().iterator();

      String key;
      String value;
      do {
         if (!var8.hasNext()) {
            Pattern defaultJarPattern;
            if (executionMode == ExecutionMode.CLUSTER_YARN_STREAMING) {
               defaultJarPattern = CLUSTER_BOOTSTRAP_JAR_PATTERN;
            } else {
               defaultJarPattern = CLUSTER_BOOTSTRAP_API_JAR_PATTERN;
            }

            return defaultJarPattern;
         }

         Map.Entry entry = (Map.Entry)var8.next();
         key = (String)entry.getKey();
         value = (String)entry.getValue();
         this.getLog().debug("Datacollector library properties key : '{}', value: '{}'", key, value);
      } while(!key.equals("cluster.bootstrap.jar.regex_" + executionMode + "_" + stageDefinition.getClassName()));

      this.getLog().info("Using bootstrap jar pattern: '{}'", value);
      return Pattern.compile(value + "-\\d+.*");
   }

   private void addToSourceConfigs(Map sourceConfigs, List arrayListValues) {
      Iterator var3 = arrayListValues.iterator();

      while(var3.hasNext()) {
         Map map = (Map)var3.next();
         String confKey = null;
         String confValue = null;
         Iterator var7 = map.entrySet().iterator();

         while(var7.hasNext()) {
            Map.Entry mapEntry = (Map.Entry)var7.next();
            String mapKey = (String)mapEntry.getKey();
            Object mapValue = mapEntry.getValue();
            switch (mapKey) {
               case "key":
                  confKey = String.valueOf(mapValue);
                  break;
               case "value":
                  confValue = this.canCastToString(mapValue) ? String.valueOf(mapValue) : null;
                  break;
               default:
                  confKey = mapKey;
                  confValue = this.canCastToString(mapValue) ? String.valueOf(mapValue) : null;
            }

            if (confKey != null && confValue != null) {
               sourceConfigs.put(confKey, confValue);
            }
         }
      }

   }

   private boolean canCastToString(Object value) {
      return value instanceof String || value instanceof Number || value.getClass().isPrimitive() || value instanceof Boolean;
   }

   static {
      executionModeToAppLogPath = (new ImmutableMap.Builder()).put(ExecutionMode.CLUSTER_YARN_STREAMING, "${spark.yarn.app.container.log.dir}/sdc.log").put(ExecutionMode.CLUSTER_BATCH, "${yarn.app.container.log.dir}/sdc.log").build();
      LOG = LoggerFactory.getLogger(BaseClusterProvider.class);
   }

   private static enum ClusterOrigin {
      HDFS,
      KAFKA;

      // $FF: synthetic method
      private static ClusterOrigin[] $values() {
         return new ClusterOrigin[]{HDFS, KAFKA};
      }
   }
}
