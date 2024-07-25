package com.streamsets.datacollector.lib.emr.validation;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.services.cloudformation.AmazonCloudFormationClient;
import com.amazonaws.services.cloudformation.AmazonCloudFormationClientBuilder;
import com.amazonaws.services.cloudformation.model.AmazonCloudFormationException;
import com.streamsets.datacollector.lib.emr.EMRErrors;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnection;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CloudFormationClientValidator {
   private static final Logger LOG = LoggerFactory.getLogger(CloudFormationClientValidator.class);
   private final IssueCollector issueCollector;
   private final AWSCredentialsProvider credentialsProvider;
   private final String region;
   private AmazonCloudFormationClient cloudFormationClient;

   public CloudFormationClientValidator(IssueCollector issueCollector, EMRClusterConnection connection, AWSCredentialsProvider credentialsProvider) {
      this.credentialsProvider = credentialsProvider;
      this.region = connection.region == AwsRegion.OTHER ? connection.customRegion : connection.region.getId();
      this.issueCollector = issueCollector;
   }

   public void validateCloudFormationClient() {
      try {
         this.cloudFormationClient = (AmazonCloudFormationClient)((AmazonCloudFormationClientBuilder)((AmazonCloudFormationClientBuilder)AmazonCloudFormationClientBuilder.standard().withCredentials(this.credentialsProvider)).withRegion(this.region)).build();
      } catch (AmazonCloudFormationException var2) {
         LOG.error("Unrecognized error when building CloudFormation client.", var2);
         this.issueCollector.add("connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0100);
      }

   }

   public void shutdown() {
      if (this.cloudFormationClient != null) {
         this.cloudFormationClient.shutdown();
      }

   }
}
