package com.streamsets.datacollector.cluster;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableList;
import com.google.common.io.Files;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.security.SecurityConfiguration;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.SystemProcessFactory;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.util.SystemProcess;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import javax.annotation.Nullable;
import org.apache.commons.io.FileUtils;

public class ShellClusterProvider extends BaseClusterProvider {
   private static final String KERBEROS_AUTH = "KERBEROS_AUTH";
   private static final String KERBEROS_KEYTAB = "KERBEROS_KEYTAB";
   private static final String KERBEROS_PRINCIPAL = "KERBEROS_PRINCIPAL";
   private static final String STAGING_DIR = "STAGING_DIR";
   private static final String ETC_TAR_ARCHIVE = "ETC_TAR_ARCHIVE";
   private static final String LIBS_TAR_ARCHIVE = "LIBS_TAR_ARCHIVE";
   private static final String RESOURCES_TAR_ARCHIVE = "RESOURCES_TAR_ARCHIVE";
   private static final String MAPR_UNAME_PWD_SECURITY_ENABLED_KEY = "maprlogin.password.enabled";
   private final File clusterManagerScript;
   private StageLibraryTask stageLibraryTask;
   private final YARNStatusParser yarnStatusParser;

   public ShellClusterProvider(RuntimeInfo runtimeInfo, @Nullable SecurityConfiguration securityConfiguration, Configuration conf, StageLibraryTask stageLibraryTask) {
      super(runtimeInfo, securityConfiguration, conf, stageLibraryTask);
      this.clusterManagerScript = new File(runtimeInfo.getLibexecDir(), "_cluster-manager");
      Utils.checkState(this.clusterManagerScript.isFile(), errorString("_cluster-manager does not exist: {}", new Object[]{this.clusterManagerScript}));
      Utils.checkState(this.clusterManagerScript.canExecute(), errorString("_cluster-manager is not executable: {}", new Object[]{this.clusterManagerScript}));
      this.yarnStatusParser = new YARNStatusParser();
   }

   protected SystemProcessFactory getSystemProcessFactory() {
      return new SystemProcessFactory();
   }

   protected File getClusterManagerScript() {
      return this.clusterManagerScript;
   }

   private void addKerberosConfiguration(Map environment) {
      if (this.getSecurityConfiguration() != null) {
         environment.put("KERBEROS_AUTH", String.valueOf(this.getSecurityConfiguration().isKerberosEnabled()));
         if (this.getSecurityConfiguration().isKerberosEnabled()) {
            environment.put("KERBEROS_PRINCIPAL", this.getSecurityConfiguration().getKerberosPrincipal());
            environment.put("KERBEROS_KEYTAB", this.getSecurityConfiguration().getKerberosKeytab());
         }
      }

   }

   private void addProxyUserConfiguration(Map environment, String user) {
      if (user != null) {
         this.getLog().info("Will submit MR job as user {}", user);
         environment.put("HADOOP_PROXY_USER", user);
      }

   }

   public void killPipeline(File tempDir, ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException {
      String appId = applicationState.getAppId();
      Map environment = new HashMap();
      environment.put("CLUSTER_TYPE", "yarn");
      this.addKerberosConfiguration(environment);
      ImmutableList.Builder args = ImmutableList.builder();
      args.add(this.clusterManagerScript.getAbsolutePath());
      args.add("kill");
      args.add(appId);
      PipelineBeanCreator.get().getExecutionMode(pipelineConfiguration, new ArrayList());
      SystemProcess process = this.getSystemProcessFactory().create(BaseClusterProvider.class.getSimpleName(), tempDir, args.build());

      try {
         process.start(environment);
         if (!process.waitFor(30L, TimeUnit.SECONDS)) {
            throw new TimeoutException(errorString("Kill command for {} timed out.", new Object[]{appId}));
         }
      } finally {
         process.cleanup();
      }

   }

   public ClusterPipelineStatus getStatus(File tempDir, ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException {
      String appId = applicationState.getAppId();
      Map environment = new HashMap();
      environment.put("CLUSTER_TYPE", "yarn");
      this.addKerberosConfiguration(environment);
      ImmutableList.Builder args = ImmutableList.builder();
      args.add(this.clusterManagerScript.getAbsolutePath());
      args.add("status");
      args.add(applicationState.getAppId());
      PipelineBeanCreator.get().getExecutionMode(pipelineConfiguration, new ArrayList());
      SystemProcess process = this.getSystemProcessFactory().create(BaseClusterProvider.class.getSimpleName(), tempDir, args.build());

      ClusterPipelineStatus var11;
      try {
         process.start(environment);
         if (!process.waitFor(30L, TimeUnit.SECONDS)) {
            throw new TimeoutException(errorString("YARN status command for {} timed out.", new Object[]{applicationState.getAppId()}));
         }

         if (process.exitValue() != 0) {
            throw new IllegalStateException(errorString("Status command for {} failed with exit code {}.", new Object[]{applicationState.getAppId(), process.exitValue()}));
         }

         String status = this.yarnStatusParser.parseStatus(process.getAllOutput());
         var11 = ClusterPipelineStatus.valueOf(status);
      } finally {
         process.cleanup();
      }

      return var11;
   }

   public void cleanUp(ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws IOException {
   }

   protected ApplicationState startPipelineExecute(File outputDir, Map sourceInfo, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean, long timeToWaitForFailure, File stagingDir, String clusterToken, File clusterBootstrapJar, File bootstrapJar, Set jarsToShip, File libsTarGz, File resourcesTarGz, File etcTarGz, File sdcPropertiesFile, File log4jProperties, String clusterBootstrapApiJar, String user, List errors) throws IOException {
      ExecutionMode executionMode = PipelineBeanCreator.get().getExecutionMode(pipelineConfiguration, new ArrayList());
      Map environment = new HashMap(pipelineConfigBean.clusterLauncherEnv);
      this.addKerberosConfiguration(environment);
      errors.clear();
      PipelineConfigBean config = PipelineBeanCreator.get().create(pipelineConfiguration, errors, null, user, new HashMap());
      Utils.checkArgument(config != null, Utils.formatL("Invalid pipeline configuration: {}", new Object[]{errors}));
      String numExecutors = config.workerCount == 0L ? (String)sourceInfo.get("num-executors") : String.valueOf(config.workerCount);
      String securityProtocol = (String)sourceInfo.get("EXTRA_KAFKA_CONFIG_PREFIX_security.protocol");
      boolean secureKafka = false;
      if (securityProtocol != null && securityProtocol.toUpperCase().contains("SASL")) {
         secureKafka = true;
      }

      File hostingDir = null;
      String slaveJavaOpts = config.clusterSlaveJavaOpts + (String)Optional.ofNullable(System.getProperty("maprlogin.password.enabled")).map((opValue) -> {
         return !config.clusterSlaveJavaOpts.contains("maprlogin.password.enabled") ? " -Dmaprlogin.password.enabled=" + opValue : "";
      }).orElse("");
      this.getLog().info("Slave Java Opts : {}", slaveJavaOpts);
      List args;
      if (executionMode == ExecutionMode.CLUSTER_BATCH) {
         this.addProxyUserConfiguration(environment, (String)sourceInfo.get("HADOOP_PROXY_USER"));
         this.getLog().info("Submitting MapReduce Job");
         environment.put("CLUSTER_TYPE", "mr");
         args = this.generateMRArgs(this.getClusterManagerScript().getAbsolutePath(), String.valueOf(config.clusterSlaveMemory), slaveJavaOpts, libsTarGz.getAbsolutePath(), etcTarGz.getAbsolutePath(), resourcesTarGz.getAbsolutePath(), log4jProperties.getAbsolutePath(), bootstrapJar.getAbsolutePath(), sdcPropertiesFile.getAbsolutePath(), clusterBootstrapJar.getAbsolutePath(), jarsToShip);
      } else {
         if (executionMode != ExecutionMode.CLUSTER_YARN_STREAMING) {
            throw new IllegalStateException(Utils.format("Incorrect execution mode: {}", new Object[]{executionMode}));
         }

         this.getLog().info("Submitting Spark Job on Yarn");
         environment.put("CLUSTER_TYPE", "yarn");
         args = this.generateSparkArgs(this.getClusterManagerScript().getAbsolutePath(), String.valueOf(config.clusterSlaveMemory), slaveJavaOpts, config.sparkConfigs, numExecutors, libsTarGz.getAbsolutePath(), etcTarGz.getAbsolutePath(), resourcesTarGz.getAbsolutePath(), log4jProperties.getAbsolutePath(), bootstrapJar.getAbsolutePath(), jarsToShip, pipelineConfiguration.getTitle(), clusterBootstrapApiJar, secureKafka);
      }

      SystemProcess process = this.getSystemProcessFactory().create(BaseClusterProvider.class.getSimpleName(), outputDir, args);
      this.getLog().info("Starting: " + process);

      try {
         process.start(environment);
         long start = System.currentTimeMillis();
         Set applicationIds = new HashSet();

         long elapsedSeconds;
         String appId;
         do {
            elapsedSeconds = TimeUnit.SECONDS.convert(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
            this.getLog().debug("Waiting for application id, elapsed seconds: " + elapsedSeconds);
            if (applicationIds.size() > 1) {
               throw new IllegalStateException(errorString("Found more than one application id: {}", new Object[]{applicationIds}));
            }

            if (!applicationIds.isEmpty()) {
               appId = (String)applicationIds.iterator().next();
               ApplicationState applicationState = new ApplicationState();
               applicationState.setAppId(appId);
               applicationState.setSdcToken(clusterToken);
               ApplicationState var47 = applicationState;
               return var47;
            }

            if (!ThreadUtil.sleep(1000L)) {
               if (hostingDir != null) {
                  FileUtils.deleteQuietly((File)hostingDir);
               }

               throw new IllegalStateException("Interrupted while waiting for pipeline to start");
            }

            List lines = new ArrayList();
            lines.addAll(process.getOutput());
            lines.addAll(process.getError());
            Iterator var37 = lines.iterator();

            while(var37.hasNext()) {
               String line = (String)var37.next();
               Matcher m = YARN_APPLICATION_ID_REGEX.matcher(line);
               if (m.find()) {
                  this.getLog().info("Found application id " + m.group(1));
                  applicationIds.add(m.group(1));
               }

               m = NO_VALID_CREDENTIALS.matcher(line);
               if (m.find()) {
                  this.getLog().info("Kerberos Error found on line: " + line);
                  appId = "Kerberos Error: " + m.group(1);
                  throw new IOException(appId);
               }
            }
         } while(elapsedSeconds <= timeToWaitForFailure);

         String msg = Utils.format("Timed out after waiting {} seconds for for cluster application to start. Submit command {} alive.", new Object[]{elapsedSeconds, process.isAlive() ? "is" : "is not"});
         if (hostingDir != null) {
            FileUtils.deleteQuietly((File)hostingDir);
         }

         Iterator idIterator = applicationIds.iterator();
         if (idIterator.hasNext()) {
            appId = (String)idIterator.next();
            SystemProcess var40 = this.getSystemProcessFactory().create("yarn", Files.createTempDir(), Arrays.asList("logs", "-applicationId", appId));
         }

         throw new IllegalStateException(msg);
      } finally {
         process.cleanup();
      }
   }

   private List generateMRArgs(String clusterManager, String slaveMemory, String javaOpts, String libsTarGz, String etcTarGz, String resourcesTarGz, String log4jProperties, String bootstrapJar, String sdcPropertiesFile, String clusterBootstrapJar, Set jarsToShip) {
      List args = new ArrayList();
      args.add(clusterManager);
      args.add("start");
      args.add("jar");
      args.add(clusterBootstrapJar);
      args.add("com.streamsets.pipeline.BootstrapClusterBatch");
      args.add("-archives");
      args.add(Joiner.on(",").join(libsTarGz, etcTarGz, new Object[]{resourcesTarGz}));
      args.add("-D");
      args.add("mapreduce.job.log4j-properties-file=" + log4jProperties);
      args.add("-libjars");
      StringBuilder libJarString = new StringBuilder(bootstrapJar);
      Iterator var14 = jarsToShip.iterator();

      while(var14.hasNext()) {
         String jarToShip = (String)var14.next();
         libJarString.append(",").append(jarToShip);
      }

      args.add(libJarString.toString());
      args.add(sdcPropertiesFile);
      args.add(Joiner.on(" ").join(String.format("-Xmx%sm", slaveMemory), javaOpts, new Object[]{"-javaagent:./" + (new File(bootstrapJar)).getName()}));
      return args;
   }

   private List generateSparkArgs(String clusterManager, String slaveMemory, String javaOpts, Map extraSparkConfigs, String numExecutors, String libsTarGz, String etcTarGz, String resourcesTarGz, String log4jProperties, String bootstrapJar, Set jarsToShip, String pipelineTitle, String clusterBootstrapJar, boolean secureKafka) {
      List args = new ArrayList();
      args.add(clusterManager);
      args.add("start");
      args.add("--master");
      args.add("yarn");
      args.add("--deploy-mode");
      args.add("cluster");
      args.add("--executor-memory");
      args.add(slaveMemory + "m");
      args.add("--executor-cores");
      args.add("1");
      this.checkNumExecutors(numExecutors);
      args.add("--num-executors");
      args.add(numExecutors);
      args.add("--archives");
      args.add(Joiner.on(",").join(libsTarGz, etcTarGz, new Object[]{resourcesTarGz}));
      args.add("--files");
      args.add(log4jProperties);
      args.add("--jars");
      StringBuilder libJarString = new StringBuilder(bootstrapJar);
      Iterator var17 = jarsToShip.iterator();

      String loginConf;
      while(var17.hasNext()) {
         loginConf = (String)var17.next();
         libJarString.append(",").append(loginConf);
      }

      args.add(libJarString.toString());
      if (this.getSecurityConfiguration() != null && this.getSecurityConfiguration().isKerberosEnabled()) {
         args.add("--keytab");
         args.add(this.getSecurityConfiguration().getKerberosKeytab());
         args.add("--principal");
         args.add(this.getSecurityConfiguration().getKerberosPrincipal());
      }

      if (secureKafka) {
         String jaasPath = System.getProperty("java.security.auth.login.config");
         loginConf = "-Djava.security.auth.login.config";
         args.add("--conf");
         args.add(Joiner.on("=").join("spark.driver.extraJavaOptions", loginConf, new Object[]{jaasPath}));
         javaOpts = Utils.format("{} {}={}", new Object[]{javaOpts, loginConf, jaasPath});
      }

      args.add("--conf");
      args.add("spark.executor.extraJavaOptions=" + Joiner.on(" ").join("-javaagent:./" + (new File(bootstrapJar)).getName(), javaOpts, new Object[0]));
      extraSparkConfigs.forEach((k, v) -> {
         args.add("--conf");
         args.add(k + "=" + v);
      });
      args.add("--name");
      args.add("StreamSets Data Collector: " + pipelineTitle);
      args.add("--class");
      args.add("com.streamsets.pipeline.BootstrapClusterStreaming");
      args.add(clusterBootstrapJar);
      return args;
   }

   private void checkNumExecutors(String numExecutorsString) {
      Utils.checkNotNull(numExecutorsString, "Number of executors not found");

      int numExecutors;
      try {
         numExecutors = Integer.parseInt(numExecutorsString);
      } catch (NumberFormatException var4) {
         throw new IllegalArgumentException("Number of executors is not a valid integer");
      }

      Utils.checkArgument(numExecutors > 0, "Number of executors cannot be less than 1");
   }
}
