package com.streamsets.datacollector.lib.emr;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.streamsets.datacollector.lib.emr.validation.CloudFormationClientValidator;
import com.streamsets.datacollector.lib.emr.validation.EMRClusterConnectionVerifierException;
import com.streamsets.datacollector.lib.emr.validation.EmrClientValidator;
import com.streamsets.datacollector.lib.emr.validation.IssueCollector;
import com.streamsets.datacollector.lib.emr.validation.S3ClientValidator;
import com.streamsets.datacollector.lib.emr.validation.ServiceCatalogClientValidator;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnection;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnectionGroups;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.util.List;
import org.jetbrains.annotations.Nullable;

@StageDef(
   version = 1,
   label = "AWS EMR Connection Verifier",
   description = "Verifies connections for Amazon EMR Cluster",
   upgraderDef = "upgrader/EMRClusterConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(EMRClusterConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AWS_EMR_CLUSTER",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class EMRClusterConnectionVerifier extends AbstractEMRConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AWS_EMR_CLUSTER",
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
   public EMRClusterConnection connection;
   private S3ClientValidator s3ClientValidator;
   private EmrClientValidator emrClientValidator;
   private CloudFormationClientValidator cloudFormationClientValidator;
   private ServiceCatalogClientValidator serviceCatalogClientValidator;

   protected List initConnection() {
      String region = this.connection.region == AwsRegion.OTHER ? this.connection.customRegion : this.connection.region.getId();
      AWSCredentialsProvider credentialsProvider = AWSUtil.getCredentialsProvider(this.connection.awsConfig.credentialMode, this.connection.awsConfig.awsAccessKeyId.get(), this.connection.awsConfig.awsSecretAccessKey.get());
      return this.validateAll(credentialsProvider, region);
   }

   private @Nullable List validateAll(AWSCredentialsProvider credentialsProvider, String region) {
      IssueCollector issueCollector = new IssueCollector(this.getContext());

      try {
         this.emrClientValidator = new EmrClientValidator(issueCollector, this.connection, credentialsProvider);
         this.emrClientValidator.validateEmrClientCreation();
         this.s3ClientValidator = new S3ClientValidator(issueCollector, credentialsProvider, region);
         this.s3ClientValidator.validateS3URI(this.connection.s3StagingUri, "connection.s3StagingUri", "Staging URI");
         this.validateEmrClusterOption(issueCollector, credentialsProvider);
      } catch (EMRClusterConnectionVerifierException var5) {
         return issueCollector.getIssues();
      }

      return issueCollector.getIssues();
   }

   private void validateEmrClusterOption(IssueCollector issueCollector, AWSCredentialsProvider credentialsProvider) throws EMRClusterConnectionVerifierException {
      switch (this.connection.emrClusterOption) {
         case PROVISION_CLUSTER:
            if (this.connection.loggingEnabled) {
               this.s3ClientValidator.validateS3URI(this.connection.s3LogUri, "connection.s3LogUri", "S3 Log URI");
            }

            this.emrClientValidator.validateClusterProvisioning();
            break;
         case EXISTING_CLUSTER:
            this.emrClientValidator.validateExistingClusterId(this.connection.clusterId);
            break;
         case AWS_SERVICE_CATALOG:
            this.cloudFormationClientValidator = new CloudFormationClientValidator(issueCollector, this.connection, credentialsProvider);
            this.cloudFormationClientValidator.validateCloudFormationClient();
            this.serviceCatalogClientValidator = new ServiceCatalogClientValidator(issueCollector, this.connection, credentialsProvider);
            this.serviceCatalogClientValidator.validateServiceCatalog(this.connection.productId);
      }

   }

   protected void destroyConnection() {
      try {
         if (this.emrClientValidator != null) {
            this.emrClientValidator.shutdown();
         }
      } finally {
         if (this.s3ClientValidator != null) {
            try {
               this.s3ClientValidator.shutdown();
            } finally {
               if (this.cloudFormationClientValidator != null) {
                  try {
                     this.cloudFormationClientValidator.shutdown();
                  } finally {
                     if (this.serviceCatalogClientValidator != null) {
                        this.serviceCatalogClientValidator.shutdown();
                     }

                  }
               }

            }
         }

      }

   }
}
