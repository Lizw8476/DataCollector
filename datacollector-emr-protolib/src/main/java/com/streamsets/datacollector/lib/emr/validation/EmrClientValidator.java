package com.streamsets.datacollector.lib.emr.validation;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.services.elasticmapreduce.AmazonElasticMapReduce;
import com.amazonaws.services.elasticmapreduce.AmazonElasticMapReduceClientBuilder;
import com.amazonaws.services.elasticmapreduce.model.AmazonElasticMapReduceException;
import com.amazonaws.services.elasticmapreduce.model.DescribeClusterRequest;
import com.amazonaws.services.elasticmapreduce.model.DescribeClusterResult;
import com.amazonaws.services.omics.model.NotSupportedOperationException;
import com.streamsets.datacollector.lib.emr.EMRErrors;
import com.streamsets.pipeline.stage.common.emr.BootstrapActionSource;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnection;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmrClientValidator {
   private static final Logger LOG = LoggerFactory.getLogger(EmrClientValidator.class);
   private static final String EMR_VERSION_PATTERN = "^(\\d+)\\.(\\d+)\\.(\\d+)$";
   private final EMRClusterConnection connection;
   private final AWSCredentialsProvider credentialsProvider;
   private final String region;
   private final IssueCollector issueCollector;
   private AmazonElasticMapReduce emrClient;

   public EmrClientValidator(IssueCollector issueCollector, EMRClusterConnection connection, AWSCredentialsProvider credentialsProvider) {
      this.issueCollector = issueCollector;
      this.connection = connection;
      this.credentialsProvider = credentialsProvider;
      this.region = connection.region == AwsRegion.OTHER ? connection.customRegion : connection.region.getId();
   }

   public void validateEmrClientCreation() {
      try {
         this.emrClient = (AmazonElasticMapReduce)((AmazonElasticMapReduceClientBuilder)((AmazonElasticMapReduceClientBuilder)AmazonElasticMapReduceClientBuilder.standard().withCredentials(this.credentialsProvider)).withRegion(this.region)).build();
         this.emrClient.listClusters();
      } catch (AmazonServiceException var2) {
         this.addIssue(var2);
      }

   }

   private void addIssue(AmazonServiceException e) {
      switch (AWSErrorCodes.fromCodeName(e.getErrorCode())) {
         case UNRECOGNIZED_CLIENT:
            LOG.error("The security token included in the request is invalid", e);
            this.issueCollector.add("connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0510);
            break;
         case INVALID_SIGNATURE:
            LOG.error("The security token included in the request is invalid", e);
            this.issueCollector.add("connection.awsConfig.awsSecretAccessKey", EMRErrors.EMR_0510);
            break;
         case UNKNOWN:
            LOG.error("Unrecognized error when building EMR client.", e);
            this.issueCollector.add("connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0100);
            break;
         default:
            throw new NotSupportedOperationException(e.getErrorCode() + " is not supported");
      }

   }

   public void validateExistingClusterId(String clusterId) {
      if (this.emrClient != null) {
         DescribeClusterRequest request = (new DescribeClusterRequest()).withClusterId(clusterId);

         try {
            DescribeClusterResult result = this.emrClient.describeCluster(request);
            if (result != null && result.getCluster() != null) {
               LOG.debug("Found cluster: {} ({})", result.getCluster().getName(), result.getCluster().getId());
            } else {
               LOG.debug("null describeCluster result, or cluster in result");
               this.issueCollector.add("connection.clusterId", EMRErrors.EMR_1200, clusterId);
            }
         } catch (AmazonElasticMapReduceException var4) {
            LOG.error("AmazonElasticMapReduceException from describeCluster request", var4);
            this.issueCollector.add("connection.clusterId", EMRErrors.EMR_1250, clusterId);
         }

      }
   }

   public void validateClusterProvisioning() {
      this.validateBootstrapActions();
      this.validateStepConcurrency();
   }

   private void validateBootstrapActions() {
      if (this.connection.defineBootstrapActions) {
         if (this.connection.bootstrapActionSource == BootstrapActionSource.IN_PIPELINE) {
            this.validateInPipelineBootstrapActions();
         } else {
            if (this.connection.bootstrapActionSource != BootstrapActionSource.IN_S3) {
               throw new UnsupportedOperationException(this.connection.bootstrapActionSource + " is not supported");
            }

            this.validateInS3BootstrapActions();
         }
      }

   }

   private void validateStepConcurrency() {
      if (this.connection.stepConcurrency > 1) {
         Pattern regex = Pattern.compile("^(\\d+)\\.(\\d+)\\.(\\d+)$");
         Matcher match = regex.matcher(this.connection.emrVersion);
         if (match.find()) {
            int major = Integer.parseInt(match.group(1));
            int minor = Integer.parseInt(match.group(2));
            boolean concurrencySupported = major > 5 || major == 5 && minor >= 28;
            if (!concurrencySupported) {
               this.issueCollector.add("connection.stepConcurrency", EMRErrors.EMR_1400, this.connection.stepConcurrency, this.connection.emrVersion);
            }
         } else {
            LOG.warn("Configured EMR version is {}, but expected a format {}", this.connection.emrVersion, "^(\\d+)\\.(\\d+)\\.(\\d+)$");
         }
      }

   }

   private void validateInPipelineBootstrapActions() {
      if (this.connection.bootstrapActionScripts.isEmpty()) {
         this.issueCollector.add("connection.bootstrapActionScripts", EMRErrors.EMR_1310);
      } else if (this.connection.bootstrapActionScripts.size() > 16) {
         this.issueCollector.add("connection.bootstrapActionScripts", EMRErrors.EMR_1300, this.connection.bootstrapActionScripts.size());
      }

      if (this.connection.bootstrapActionScripts.stream().anyMatch((bas) -> {
         return ((String)Optional.ofNullable(bas.script).orElse("")).trim().isEmpty();
      })) {
         this.issueCollector.add("connection.bootstrapActionScripts", EMRErrors.EMR_1330);
      }

   }

   private void validateInS3BootstrapActions() {
      if (this.connection.bootstrapActions.isEmpty()) {
         this.issueCollector.add("connection.bootstrapActions", EMRErrors.EMR_1310);
      } else if (this.connection.bootstrapActions.size() > 16) {
         this.issueCollector.add("connection.bootstrapActions", EMRErrors.EMR_1300, this.connection.bootstrapActions.size());
      }

      if (this.connection.bootstrapActions.stream().anyMatch((ba) -> {
         return ((String)Optional.ofNullable(ba.location).orElse("")).trim().isEmpty();
      })) {
         this.issueCollector.add("connection.bootstrapActions", EMRErrors.EMR_1320);
      }

   }

   public void shutdown() {
      if (this.emrClient != null) {
         this.emrClient.shutdown();
      }

   }
}
