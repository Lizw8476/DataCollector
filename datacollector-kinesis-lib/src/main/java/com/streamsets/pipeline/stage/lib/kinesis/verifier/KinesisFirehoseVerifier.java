package com.streamsets.pipeline.stage.lib.kinesis.verifier;

import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.kinesisfirehose.AmazonKinesisFirehose;
import com.amazonaws.services.kinesisfirehose.AmazonKinesisFirehoseClientBuilder;
import com.amazonaws.services.kinesisfirehose.model.DescribeDeliveryStreamRequest;
import com.amazonaws.services.kinesisfirehose.model.ResourceNotFoundException;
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
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.destination.kinesis.Groups;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.kinesis.AwsKinesisConnectionGroups;
import com.streamsets.pipeline.stage.lib.kinesis.AwsKinesisFirehoseConnection;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@StageDef(
   version = 1,
   label = "Amazon Kinesis Firehose Connection Verifier",
   description = "Verifies connections for Amazon Kinesis Firehose",
   upgraderDef = "upgrader/AwsKinesisConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AwsKinesisConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AWS_KINESIS_FIREHOSE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class KinesisFirehoseVerifier extends ConnectionVerifier {
   private static final String STREAM_EXIST_PREFIX = "streamsets-kinesis-veri-";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AWS_KINESIS_FIREHOSE",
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
   public AwsKinesisFirehoseConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      Regions region = AWSUtil.getRegion(this.connection.region, this.connection.endpoint);

      try {
         AmazonKinesisFirehoseClientBuilder builder = AmazonKinesisFirehoseClientBuilder.standard();
         if (region == null) {
            builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.connection.endpoint, null));
         } else {
            builder.withRegion(region);
         }

         AmazonKinesisFirehose firehoseClient = (AmazonKinesisFirehose)((AmazonKinesisFirehoseClientBuilder)builder.withCredentials(AWSKinesisUtil.getCredentialsProvider(this.connection.awsConfig, this.getContext(), region, this.connection.endpoint))).build();
         firehoseClient.describeDeliveryStream((new DescribeDeliveryStreamRequest()).withDeliveryStreamName("streamsets-kinesis-veri-" + UUID.randomUUID().toString()));
      } catch (ResourceNotFoundException var5) {
      } catch (Exception var6) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "connection", Errors.KINESIS_22, new Object[]{var6.toString()}));
      }

      return issues;
   }
}
