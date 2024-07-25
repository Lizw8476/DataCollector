package com.streamsets.pipeline.stage.origin.sqs;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSClientBuilder;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.sqs.AwsSqsConnection;
import com.streamsets.pipeline.stage.common.sqs.AwsSqsConnectionGroups;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Amazon SQS Connection Verifier",
   description = "Verifies connections for Amazon SQS",
   upgraderDef = "upgrader/AwsSqsConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AwsSqsConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AWS_SQS",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class AwsSqsConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(AwsSqsConnectionVerifier.class);
   private static final String SQS_CONNECTION_CONFIG_PREFIX = "connection";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AWS_SQS",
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
   public AwsSqsConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      if (this.connection.region != AwsRegion.OTHER || this.connection.endpoint != null && !this.connection.endpoint.isEmpty()) {
         ClientConfiguration clientConfiguration = null;
         AWSCredentialsProvider credentials = null;

         try {
            clientConfiguration = AWSUtil.getClientConfiguration(this.connection.proxyConfig);
         } catch (StageException var10) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "connectionproxyConfig", Errors.SQS_10, new Object[]{var10.getMessage(), var10}));
         }

         Regions region = AWSUtil.getRegion(this.connection.region, this.connection.endpoint);

         try {
            credentials = AWSUtil.getCredentialsProvider(this.connection.awsConfig, this.connection.proxyConfig, this.getContext(), region, this.connection.endpoint);
         } catch (StageException var9) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "connectionawsConfig", Errors.SQS_11, new Object[]{var9.getMessage(), var9}));
         }

         if (issues.isEmpty()) {
            AmazonSQSClientBuilder builder = (AmazonSQSClientBuilder)((AmazonSQSClientBuilder)AmazonSQSClientBuilder.standard().withClientConfiguration(clientConfiguration)).withCredentials(credentials);
            if (region == null) {
               builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.connection.endpoint, null));
            } else {
               builder.withRegion(region.getName());
            }

            try {
               AmazonSQS validationClient = (AmazonSQS)builder.build();
               validationClient.listQueues();
            } catch (Exception var8) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
               LOG.error(ErrorLogFormatter.formatException(Errors.SQS_14, var8, new Object[]{errorInformation}));
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "connection", Errors.SQS_14, new Object[]{errorInformation, var8}));
            }
         }
      } else {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "connectionendpoint", Errors.SQS_01, new Object[0]));
      }

      return issues;
   }
}
