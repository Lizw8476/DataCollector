package com.streamsets.pipeline.stage.lib.kinesis.verifier;

import com.amazonaws.services.kinesis.model.ResourceNotFoundException;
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
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.kinesis.AwsKinesisConnectionGroups;
import com.streamsets.pipeline.stage.lib.kinesis.AwsKinesisStreamConnection;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisUtil;
import com.streamsets.pipeline.stage.origin.kinesis.Groups;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Amazon Kinesis Stream Connection Verifier",
   description = "Verifies connections for Amazon Kinesis DataStreams",
   upgraderDef = "upgrader/AwsKinesisConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AwsKinesisConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AWS_KINESIS_STREAM",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class KinesisStreamVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(KinesisStreamVerifier.class);
   private static final String STREAM_EXIST_PREFIX = "streamsets-kinesis-veri-";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AWS_KINESIS_STREAM",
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
   public AwsKinesisStreamConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();

      try {
         KinesisUtil.getShardCount(AWSKinesisUtil.getClientConfiguration(this.connection.proxyConfig), this.connection, "streamsets-kinesis-veri-" + UUID.randomUUID().toString(), this.getContext());
      } catch (ResourceNotFoundException var3) {
      } catch (Exception var4) {
         LOG.error(Utils.format(Errors.KINESIS_12.getMessage(), new Object[]{var4.toString()}), var4);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "connection", Errors.KINESIS_12, new Object[]{var4.toString()}));
      }

      return issues;
   }
}
