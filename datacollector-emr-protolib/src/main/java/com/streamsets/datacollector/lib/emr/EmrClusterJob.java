package com.streamsets.datacollector.lib.emr;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.elasticmapreduce.AmazonElasticMapReduce;
import com.amazonaws.services.elasticmapreduce.AmazonElasticMapReduceClientBuilder;
import com.amazonaws.services.elasticmapreduce.model.ActionOnFailure;
import com.amazonaws.services.elasticmapreduce.model.AddJobFlowStepsRequest;
import com.amazonaws.services.elasticmapreduce.model.AddJobFlowStepsResult;
import com.amazonaws.services.elasticmapreduce.model.ClusterStatus;
import com.amazonaws.services.elasticmapreduce.model.ClusterSummary;
import com.amazonaws.services.elasticmapreduce.model.DescribeClusterRequest;
import com.amazonaws.services.elasticmapreduce.model.DescribeClusterResult;
import com.amazonaws.services.elasticmapreduce.model.DescribeStepRequest;
import com.amazonaws.services.elasticmapreduce.model.DescribeStepResult;
import com.amazonaws.services.elasticmapreduce.model.HadoopJarStepConfig;
import com.amazonaws.services.elasticmapreduce.model.JobFlowInstancesConfig;
import com.amazonaws.services.elasticmapreduce.model.ListClustersRequest;
import com.amazonaws.services.elasticmapreduce.model.ListClustersResult;
import com.amazonaws.services.elasticmapreduce.model.RunJobFlowRequest;
import com.amazonaws.services.elasticmapreduce.model.RunJobFlowResult;
import com.amazonaws.services.elasticmapreduce.model.StepConfig;
import com.amazonaws.services.elasticmapreduce.model.StepStatus;
import com.amazonaws.services.elasticmapreduce.model.TerminateJobFlowsRequest;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.util.EMRJobConfig;
import com.streamsets.datacollector.util.EmrClusterConfig;
import com.streamsets.datacollector.util.EmrState;
import com.streamsets.pipeline.api.delegate.BaseStageLibraryDelegate;
import com.streamsets.pipeline.api.delegate.StageLibraryDelegateDef;
import com.streamsets.pipeline.api.delegate.exported.ClusterJob;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import org.apache.commons.lang3.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.yarn.api.records.ApplicationId;
import org.apache.hadoop.yarn.api.records.ApplicationReport;
import org.apache.hadoop.yarn.api.records.FinalApplicationStatus;
import org.apache.hadoop.yarn.api.records.YarnApplicationState;
import org.apache.hadoop.yarn.client.api.YarnClient;
import org.apache.hadoop.yarn.exceptions.YarnException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageLibraryDelegateDef(ClusterJob.class)
public class EmrClusterJob extends BaseStageLibraryDelegate implements ClusterJob {
   private static final Logger LOG = LoggerFactory.getLogger(EmrClusterJob.class);

   public Client getClient(Properties emrClusterProps) {
      return new Client(new EmrClusterConfig(emrClusterProps));
   }

   class Client implements ClusterJob.Client {
      private final List CLUSTER_ACTIVE_STATES = ImmutableList.of("STARTING", "BOOTSTRAPPING", "RUNNING", "WAITING");
      private final EmrClusterConfig emrClusterConfig;
      private AmazonElasticMapReduce emrClient;
      private YarnClient yarnClient;

      public Client(EmrClusterConfig emrClusterConfig) {
         this.emrClusterConfig = emrClusterConfig;
      }

      @VisibleForTesting
      AmazonElasticMapReduce getEmrClient(EmrClusterConfig emrClusterConfig) {
         if (this.emrClient == null) {
            AWSCredentialMode credentialMode = emrClusterConfig.getAwsCredentialMode();
            AWSCredentialsProvider credentialProvider = AWSUtil.getCredentialsProvider(credentialMode, emrClusterConfig.getAccessKey(), emrClusterConfig.getSecretKey());
            this.emrClient = (AmazonElasticMapReduce)((AmazonElasticMapReduceClientBuilder)((AmazonElasticMapReduceClientBuilder)AmazonElasticMapReduceClientBuilder.standard().withCredentials(credentialProvider)).withRegion(Regions.fromName(emrClusterConfig.getUserRegion()))).build();
         }

         return this.emrClient;
      }

      @VisibleForTesting
      YarnClient getYarnClient(String clusterId, EmrClusterConfig emrClusterConfig) {
         DescribeClusterRequest describeClusterRequest = (new DescribeClusterRequest()).withClusterId(clusterId);
         DescribeClusterResult result = this.getEmrClient(emrClusterConfig).describeCluster(describeClusterRequest);
         String rmHostname = result.getCluster().getMasterPublicDnsName();
         if (this.yarnClient == null) {
            this.yarnClient = YarnClient.createYarnClient();
            Configuration configuration = new Configuration();
            configuration.set("yarn.resourcemanager.hostname", rmHostname);
            this.yarnClient.init(configuration);
            this.yarnClient.start();
         }

         return this.yarnClient;
      }

      public String createCluster(String clusterName) {
         JobFlowInstancesConfig jobFlowInstancesConfig = (new JobFlowInstancesConfig()).withEc2SubnetId(this.emrClusterConfig.getEc2SubnetId()).withEmrManagedMasterSecurityGroup(this.emrClusterConfig.getMasterSecurityGroup()).withEmrManagedSlaveSecurityGroup(this.emrClusterConfig.getSlaveSecurityGroup()).withInstanceCount(this.emrClusterConfig.getInstanceCount()).withKeepJobFlowAliveWhenNoSteps(true).withMasterInstanceType(this.emrClusterConfig.getMasterInstanceType()).withSlaveInstanceType(this.emrClusterConfig.getSlaveInstanceType());
         if (StringUtils.isNotBlank(this.emrClusterConfig.getServiceAccessSecurityGroup())) {
            jobFlowInstancesConfig = jobFlowInstancesConfig.withServiceAccessSecurityGroup(this.emrClusterConfig.getServiceAccessSecurityGroup());
         }

         String emrVersion = this.emrClusterConfig.getEMRVersion();
         String emrLabelPrefix = "emr-";
         if (!StringUtils.startsWith(emrVersion, "emr-")) {
            emrVersion = "emr-" + emrVersion;
         }

         RunJobFlowRequest request = (new RunJobFlowRequest()).withName(clusterName).withReleaseLabel(emrVersion).withServiceRole(this.emrClusterConfig.getServiceRole()).withJobFlowRole(this.emrClusterConfig.getJobFlowRole()).withVisibleToAllUsers(this.emrClusterConfig.isVisibleToAllUsers()).withStepConcurrencyLevel(this.emrClusterConfig.getStepConcurrency()).withInstances(jobFlowInstancesConfig);
         if (this.emrClusterConfig.isLoggingEnabled()) {
            request.withLogUri(this.emrClusterConfig.getS3LogUri());
            if (this.emrClusterConfig.isEnableEmrDebugging()) {
               String COMMAND_RUNNER = "command-runner.jar";
               String DEBUGGING_COMMAND = "state-pusher-script";
               String DEBUGGING_NAME = "Setup Hadoop Debugging";
               StepConfig enabledebugging = (new StepConfig()).withName(DEBUGGING_NAME).withActionOnFailure(ActionOnFailure.CONTINUE).withHadoopJarStep((new HadoopJarStepConfig()).withJar(COMMAND_RUNNER).withArgs(new String[]{DEBUGGING_COMMAND}));
               request.withSteps(new StepConfig[]{enabledebugging});
            }
         }

         RunJobFlowResult result = this.getEmrClient(this.emrClusterConfig).runJobFlow(request);
         return result.getJobFlowId();
      }

      public void terminateCluster(String clusterId) {
         TerminateJobFlowsRequest terminateJobFlowsRequest = (new TerminateJobFlowsRequest()).withJobFlowIds(Arrays.asList(clusterId));
         this.getEmrClient(this.emrClusterConfig).terminateJobFlows(terminateJobFlowsRequest);
      }

      public String getActiveCluster(String clusterName) {
         ListClustersRequest listClustersRequest = (new ListClustersRequest()).withClusterStates(this.CLUSTER_ACTIVE_STATES);
         ListClustersResult result = this.getEmrClient(this.emrClusterConfig).listClusters(listClustersRequest);
         EmrClusterJob.LOG.info("Got clusters " + result.getClusters());
         Optional clusterSummary = result.getClusters().stream().filter((cs) -> {
            return cs.getName().equals(clusterName);
         }).findAny();
         return clusterSummary.isPresent() ? ((ClusterSummary)clusterSummary.get()).getId() : null;
      }

      public Properties getClusterStatus(String clusterId) {
         DescribeClusterRequest describeClusterRequest = (new DescribeClusterRequest()).withClusterId(clusterId);
         DescribeClusterResult result = this.getEmrClient(this.emrClusterConfig).describeCluster(describeClusterRequest);
         EmrState emrState = new EmrState();
         ClusterStatus clusterStatus = result.getCluster().getStatus();
         emrState.setState(clusterStatus.getState());
         if (clusterStatus.getStateChangeReason() != null) {
            emrState.setMessage(clusterStatus.getStateChangeReason().getCode() + ":" + clusterStatus.getStateChangeReason().getMessage());
         }

         EmrClusterJob.LOG.debug("State of cluster: {} is {}", clusterId, clusterStatus.getState());
         return emrState.toProperties();
      }

      public List uploadJobFiles(Properties jobProps, List files) throws IOException {
         EMRJobConfig emrJobConfig = new EMRJobConfig(jobProps);
         return (new S3Manager.Builder()).setPipelineEmrConfigs(this.emrClusterConfig).setPipelineId(emrJobConfig.getPipelineId()).setUniquePrefix(emrJobConfig.getUniquePrefix()).setFilesToUpload(files).build().upload();
      }

      public void deleteJobFiles(Properties jobProps) throws IOException {
         EMRJobConfig emrJobConfig = new EMRJobConfig(jobProps);
         (new S3Manager.Builder()).setPipelineEmrConfigs(this.emrClusterConfig).setPipelineId(emrJobConfig.getPipelineId()).setUniquePrefix(emrJobConfig.getUniquePrefix()).build().delete();
      }

      public Properties submitJob(Properties jobProps) throws IOException {
         EMRJobConfig emrJobConfig = new EMRJobConfig(jobProps);
         Utils.checkNotNull(emrJobConfig.getClusterId(), "EMR Cluster Id");
         StepConfig stepConfig = (new StepConfig()).withName(emrJobConfig.getJobName()).withActionOnFailure(ActionOnFailure.CONTINUE).withHadoopJarStep((new HadoopJarStepConfig()).withJar(emrJobConfig.getDriverJarPath()).withMainClass(emrJobConfig.getDriverMainClass()).withArgs(new String[]{emrJobConfig.getArchives(), emrJobConfig.getLibjars(), emrJobConfig.getUniquePrefix(), emrJobConfig.getJavaOpts(), emrJobConfig.getLogLevel()}));
         EmrClusterJob.LOG.debug("Step config is {}", stepConfig.toString());
         AddJobFlowStepsResult addJobFlowStepsResult = this.getEmrClient(this.emrClusterConfig).addJobFlowSteps((new AddJobFlowStepsRequest()).withJobFlowId(emrJobConfig.getClusterId()).withSteps(new StepConfig[]{stepConfig}));
         String stepId = (String)addJobFlowStepsResult.getStepIds().get(0);
         jobProps.setProperty("stepId", stepId);
         return jobProps;
      }

      public Properties getJobStatus(Properties jobProps) throws IOException {
         EMRJobConfig emrJobConfig = new EMRJobConfig(jobProps);
         Utils.checkNotNull(emrJobConfig.getClusterId(), "EMR Cluster Id");
         String message = null;
         DescribeStepResult res = this.getEmrClient(this.emrClusterConfig).describeStep((new DescribeStepRequest()).withClusterId(emrJobConfig.getClusterId()).withStepId(emrJobConfig.getStepId()));
         StepStatus status = res.getStep().getStatus();
         ApplicationId appId = null;
         EmrClusterJob.LOG.debug(Utils.format("Status of step: {} is {}", new Object[]{emrJobConfig.getStepId(), status.getState()}));
         String state;
         if ("PENDING".equals(status.getState())) {
            state = status.getState();
            if (status.getStateChangeReason() != null) {
               message = status.getStateChangeReason().getMessage();
            }
         } else if (!"COMPLETED".equals(status.getState()) && !"RUNNING".equals(status.getState())) {
            state = status.getState();
            if (status.getFailureDetails() != null) {
               message = status.getFailureDetails().getReason();
            }
         } else {
            YarnClient yarnClient = this.getYarnClient(emrJobConfig.getClusterId(), this.emrClusterConfig);
            ApplicationReport report = null;

            try {
               Iterator var10 = yarnClient.getApplications().iterator();

               while(var10.hasNext()) {
                  ApplicationReport applicationReport = (ApplicationReport)var10.next();
                  if (applicationReport.getName().contains(emrJobConfig.getUniquePrefix())) {
                     appId = applicationReport.getApplicationId();
                     break;
                  }
               }

               if (appId != null) {
                  report = yarnClient.getApplicationReport(appId);
               }
            } catch (YarnException var12) {
               throw new IOException("Failed to fetch yarn app report " + var12);
            }

            if (report != null) {
               YarnApplicationState yarnState = report.getYarnApplicationState();
               FinalApplicationStatus finalApplicationStatus = report.getFinalApplicationStatus();
               EmrClusterJob.LOG.info(Utils.format("Application state for app id: {} is {} ", new Object[]{appId, yarnState}));
               state = yarnState.name();
               if (YarnApplicationState.FINISHED == yarnState) {
                  state = finalApplicationStatus.name();
               }

               message = report.getDiagnostics();
            } else {
               state = "STARTING";
               message = "Yarn application not yet created";
            }
         }

         EmrState emrJobState = new EmrState();
         emrJobState.setState(state);
         emrJobState.setMessage(message);
         emrJobState.setAppId(appId != null ? appId.toString() : null);
         return emrJobState.toProperties();
      }

      public void terminateJob(Properties jobProps) throws IOException {
         String appIdStr = (String)Utils.checkNotNull(jobProps.getProperty("appId"), null);
         if (appIdStr == null) {
            throw new IOException("appId not present in jobProps");
         } else {
            YarnClient yarnClient = this.getYarnClient((new EMRJobConfig(jobProps)).getClusterId(), this.emrClusterConfig);
            ApplicationId appId = ApplicationId.fromString(appIdStr);

            try {
               yarnClient.killApplication(appId);
            } catch (YarnException var6) {
               throw new IOException("Failed to terminate yarn job " + var6);
            }
         }
      }
   }
}
