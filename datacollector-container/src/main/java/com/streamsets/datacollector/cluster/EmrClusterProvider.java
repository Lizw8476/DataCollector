package com.streamsets.datacollector.cluster;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Sets;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.security.SecurityConfiguration;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.delegate.exported.ClusterJob;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmrClusterProvider extends BaseClusterProvider {
   private static final Logger LOG = LoggerFactory.getLogger(EmrClusterProvider.class);

   public EmrClusterProvider(RuntimeInfo runtimeInfo, SecurityConfiguration securityConfiguration, Configuration conf, StageLibraryTask stageLibraryTask) {
      super(runtimeInfo, securityConfiguration, conf, stageLibraryTask);
   }

   public void killPipeline(File tempDir, ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException, StageException {
      Utils.checkNotNull(applicationState.getEmrConfig(), "EMR cluster config");
      Properties emrJobProps = applicationState.getEmrConfig();
      ClusterJob.Client clusterJobClient = this.getClusterJobDelegator(pipelineConfiguration).getClient(pipelineConfigBean.sdcEmrConnection.convertToProperties());
      Properties emrStateProps = clusterJobClient.getJobStatus(emrJobProps);
      String appId = emrStateProps.getProperty("appId");
      if (appId == null) {
         throw new RuntimeException("Cannot retrieve the Yarn application Id from EMR cluster");
      } else {
         emrJobProps.setProperty("appId", appId);
         clusterJobClient.terminateJob(emrJobProps);
      }
   }

   public ClusterPipelineStatus getStatus(File tempDir, ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException, StageException {
      Utils.checkNotNull(applicationState.getEmrConfig(), "EMR cluster config");
      Properties emrJobProps = applicationState.getEmrConfig();
      ClusterJob.Client clusterJobClient = this.getClusterJobDelegator(pipelineConfiguration).getClient(pipelineConfigBean.sdcEmrConnection.convertToProperties());
      Properties emrStateProps = clusterJobClient.getClusterStatus(emrJobProps.getProperty("clusterId"));
      ClusterPipelineStatus clusterPipelineStatus = EmrStatusParser.parseClusterStatus(emrStateProps);
      if (clusterPipelineStatus.equals(ClusterPipelineStatus.RUNNING)) {
         emrStateProps = clusterJobClient.getJobStatus(emrJobProps);
         clusterPipelineStatus = EmrStatusParser.parseJobStatus(emrStateProps);
      }

      return clusterPipelineStatus;
   }

   public void cleanUp(ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws IOException, StageException {
      Utils.checkNotNull(applicationState.getEmrConfig(), "EMR cluster config");
      Properties emrJobProps = applicationState.getEmrConfig();
      ClusterJob.Client clusterJobClient = this.getClusterJobDelegator(pipelineConfiguration).getClient(pipelineConfigBean.sdcEmrConnection.convertToProperties());
      if (pipelineConfigBean.sdcEmrConnection.emrClusterOption.name().equals("PROVISION_CLUSTER") && pipelineConfigBean.sdcEmrConnection.terminateCluster) {
         clusterJobClient.terminateCluster(emrJobProps.getProperty("clusterId"));
      }

      clusterJobClient.deleteJobFiles(emrJobProps);
   }

   protected ApplicationState startPipelineExecute(File outputDir, Map sourceInfo, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean, long timeToWaitForFailure, File stagingDir, String clusterToken, File clusterBootstrapJar, File bootstrapJar, Set<String> jarsToShip, File libsTarGz, File resourcesTarGz, File etcTarGz, File sdcPropertiesFile, File log4jProperties, String clusterBootstrapApiJar, String user, List errors) throws IOException, StageException {
      jarsToShip = Sets.newHashSet(jarsToShip);
      jarsToShip.add(bootstrapJar.getAbsolutePath());
      File stagingDriverJar = new File(stagingDir, (new File(clusterBootstrapApiJar)).getName());
      this.copyFile(new File(clusterBootstrapApiJar), stagingDriverJar);
      this.replaceFileInJar(stagingDriverJar.getAbsolutePath(), sdcPropertiesFile.getAbsolutePath());
      Properties clusterJobProps = pipelineConfigBean.sdcEmrConnection.convertToProperties();
      Properties jobProps = new Properties();
      jobProps.setProperty("pipelineId", pipelineConfiguration.getPipelineId());
      jobProps.setProperty("uniquePrefix", UUID.randomUUID().toString());
      jobProps.setProperty("jobName", pipelineConfiguration.getTitle());
      ClusterJob.Client clusterJobClient = this.getClusterJobDelegator(pipelineConfiguration).getClient(clusterJobProps);
      String clusterId;
      if (pipelineConfigBean.sdcEmrConnection.emrClusterOption.name().equals("PROVISION_CLUSTER")) {
         String clusterName = this.getEmrClusterName(pipelineConfigBean.sdcEmrConnection.clusterPrefix, this.getRuntimeInfo().getId(), pipelineConfiguration.getPipelineId());
         clusterId = clusterJobClient.getActiveCluster(clusterName);
         if (clusterId == null) {
            clusterId = clusterJobClient.createCluster(clusterName);
            LOG.info("Starting EMR cluster, id is {}", clusterId);
         }
      } else {
         clusterId = pipelineConfigBean.sdcEmrConnection.clusterId;
      }

      jobProps.setProperty("clusterId", clusterId);
      ApplicationState applicationState = new ApplicationState();
      boolean isError = false;

      try {
         String driverJarS3 = (String)clusterJobClient.uploadJobFiles(jobProps, ImmutableList.of(stagingDriverJar)).get(0);
         List archivesUri = clusterJobClient.uploadJobFiles(jobProps, ImmutableList.of(libsTarGz, resourcesTarGz, etcTarGz));
         List<String> libJarsS3Uris = clusterJobClient.uploadJobFiles(jobProps,
                 ImmutableList.copyOf(jarsToShip.stream().map(jarToShip -> new File(jarToShip)).iterator())
         );

         jobProps.setProperty("libjars", Joiner.on(",").join(libJarsS3Uris));
         jobProps.setProperty("archives", Joiner.on(",").join(archivesUri));
         jobProps.setProperty("driverJarPath", driverJarS3);
         jobProps.setProperty("driverMainClass", "com.streamsets.pipeline.BootstrapEmrBatch");
         jobProps.setProperty("javaopts", Joiner.on(" ").join(String.format("-Xmx%sm", pipelineConfigBean.clusterSlaveMemory), pipelineConfigBean.clusterSlaveJavaOpts, new Object[0]));
         jobProps.setProperty("logLevel", pipelineConfigBean.logLevel.getLabel());
         LOG.info("Submitting job to cluster: {}", clusterId);
         jobProps = clusterJobClient.submitJob(jobProps);
      } catch (Exception var33) {
         isError = true;
         String msg = Utils.format("Submission failed due to: {}", new Object[]{var33});
         LOG.error(msg, var33);
         throw new IOException(msg, var33);
      } finally {
         applicationState.setEmrConfig(jobProps);
         if (isError) {
            this.cleanUp(applicationState, pipelineConfiguration, pipelineConfigBean);
         }

      }

      return applicationState;
   }

   private String getEmrClusterName(String clusterPrefix, String sdcId, String pipelineId) {
      return clusterPrefix + "::" + sdcId + "::" + pipelineId;
   }

   void replaceFileInJar(String absolutePath, String fileToBeCopied) throws IOException {
      Map env = new HashMap();
      env.put("create", "true");
      URI uri = URI.create("jar:file:" + absolutePath);
      FileSystem zipfs = FileSystems.newFileSystem(uri, env);

      try {
         Path externalTxtFile = Paths.get(fileToBeCopied);
         Path pathInZipfile = zipfs.getPath("cluster_sdc.properties");
         Files.copy(externalTxtFile, pathInZipfile, StandardCopyOption.REPLACE_EXISTING);
      } catch (Throwable var9) {
         if (zipfs != null) {
            try {
               zipfs.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }
         }

         throw var9;
      }

      if (zipfs != null) {
         zipfs.close();
      }

   }

   void copyFile(File origin, File target) throws IOException {
      InputStream is = new FileInputStream(origin);

      try {
         OutputStream os = new FileOutputStream(target);

         try {
            IOUtils.copy(is, os);
         } catch (Throwable var9) {
            try {
               os.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }

            throw var9;
         }

         os.close();
      } catch (Throwable var10) {
         try {
            is.close();
         } catch (Throwable var7) {
            var10.addSuppressed(var7);
         }

         throw var10;
      }

      is.close();
   }
}
