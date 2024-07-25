package com.streamsets.datacollector.lib.emr;

import com.amazonaws.SdkClientException;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.services.elasticmapreduce.model.AmazonElasticMapReduceException;
import com.amazonaws.services.emrserverless.AWSEMRServerless;
import com.amazonaws.services.emrserverless.AWSEMRServerlessClientBuilder;
import com.amazonaws.services.emrserverless.model.GetApplicationRequest;
import com.amazonaws.services.emrserverless.model.GetApplicationResult;
import com.amazonaws.services.emrserverless.model.ResourceNotFoundException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.common.emr.EMRServerlessConnection;
import com.streamsets.pipeline.stage.common.emr.EMRServerlessConnectionGroups;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "AWS EMR Serverless Connection Verifier",
   description = "Verifies connections for Amazon EMR Serverless",
   upgraderDef = "upgrader/EMRServerlessConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(EMRServerlessConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AWS_EMR_SERVERLESS",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class EMRServerlessConnectionVerifier extends AbstractEMRConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(EMRServerlessConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AWS_EMR_SERVERLESS",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public EMRServerlessConnection connection;
   private AWSEMRServerless emrServerlessClient;
   private AmazonS3 s3Client;

   protected List initConnection() {
      List issues = new ArrayList();
      String region = this.connection.region == AwsRegion.OTHER ? this.connection.customRegion : this.connection.region.getId();
      AWSCredentialsProvider credentialsProvider = AWSUtil.getCredentialsProvider(this.connection.awsConfig.credentialMode, this.connection.awsConfig.awsAccessKeyId.get(), this.connection.awsConfig.awsSecretAccessKey.get());

      try {
         this.emrServerlessClient = (AWSEMRServerless)((AWSEMRServerlessClientBuilder)((AWSEMRServerlessClientBuilder)AWSEMRServerlessClientBuilder.standard().withRegion(region)).withCredentials(credentialsProvider)).build();
      } catch (AmazonElasticMapReduceException var6) {
         LOG.error("AmazonElasticMapReduceException attempting to build emrClient", var6);
         if (StringUtils.containsIgnoreCase(var6.getMessage(), "The security token included in the request is invalid")) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRServerlessConnectionGroups.EMR.name(), "connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0510, new Object[0]));
         }
      } catch (SdkClientException var7) {
         LOG.error("SdkClientException attempting to build emrClient", var7);
         if (StringUtils.containsIgnoreCase(var7.getMessage(), "Unable to find a region")) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRServerlessConnectionGroups.EMR.name(), "connection.customRegion", EMRErrors.EMR_0500, new Object[]{region}));
         }
      }

      if (!issues.isEmpty()) {
         return issues;
      } else {
         this.s3Client = (AmazonS3)((AmazonS3ClientBuilder)((AmazonS3ClientBuilder)AmazonS3ClientBuilder.standard().withCredentials(credentialsProvider)).withRegion(region)).build();
         this.validateS3URI(this.s3Client, this.connection.s3StagingUri, issues, EMRErrors.EMR_1100, EMRErrors.EMR_1110, "connection.s3StagingUri", "Staging URI");
         if (!issues.isEmpty()) {
            return issues;
         } else {
            if (this.connection.loggingEnabled) {
               this.validateS3URI(this.s3Client, this.connection.s3LogUri, issues, EMRErrors.EMR_1100, EMRErrors.EMR_1110, "connection.s3LogUri", "S3 Log URI");
            }

            if (!this.connection.createNewApplication) {
               try {
                  GetApplicationResult result = this.emrServerlessClient.getApplication((new GetApplicationRequest()).withApplicationId(this.connection.applicationId));
                  if (result != null && result.getApplication() != null) {
                     LOG.debug("Found EMR Serverless Application: {} ({})", result.getApplication().getName(), result.getApplication().getApplicationId());
                  } else {
                     LOG.debug("null getApplication result, or cluster in result");
                     issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRServerlessConnectionGroups.EMR.name(), "connection.applicationId", EMRErrors.EMR_1500, new Object[]{this.connection.applicationId}));
                  }
               } catch (ResourceNotFoundException var5) {
                  LOG.error("ResourceNotFoundException from getApplication request", var5);
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRServerlessConnectionGroups.EMR.name(), "connection.applicationId", EMRErrors.EMR_1510, new Object[]{this.connection.applicationId}));
               }
            }

            return issues;
         }
      }
   }

   protected void destroyConnection() {
      if (this.emrServerlessClient != null) {
         this.emrServerlessClient.shutdown();
      }

      if (this.s3Client != null) {
         this.s3Client.shutdown();
      }

   }
}
