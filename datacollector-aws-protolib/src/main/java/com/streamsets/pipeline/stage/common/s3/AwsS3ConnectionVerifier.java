package com.streamsets.pipeline.stage.common.s3;

import com.amazonaws.SdkClientException;
import com.amazonaws.services.s3.AmazonS3;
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
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Amazon S3 Connection Verifier",
   description = "Verifies connections for Amazon S3",
   upgraderDef = "upgrader/AwsS3ConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AwsS3ConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AWS_S3",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class AwsS3ConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(AwsS3ConnectionVerifier.class);
   private static final String AWS_CONNECTION_CONFIG_PREFIX = "connection";
   private static final String BUCKET_EXIST_PREFIX = "streamsets-s3-conn-veri-";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AWS_S3",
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
   public AwsS3Connection connection;
   private AmazonS3 s3Client;

   protected List initConnection() {
      List issues = new ArrayList();

      try {
         this.s3Client = S3ConnectionCreator.createS3Client(this.connection, this.getContext(), "connection", issues, -1, false);
         if (issues.isEmpty()) {
            checkConnection(this.s3Client);
         }
      } catch (StageException var4) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue("S3", "connection", var4.getErrorCode(), var4.getParams()));
      } catch (SdkClientException var5) {
         String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var5);
         LOG.debug(ErrorLogFormatter.formatException(Errors.S3_COMMON_01, var5, new Object[]{errorInfo}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue("S3", "connection", Errors.S3_COMMON_01, new Object[]{errorInfo}));
      }

      return issues;
   }

   static void checkConnection(AmazonS3 s3Client) {
      String bucket = "streamsets-s3-conn-veri-" + UUID.randomUUID();
      int attempt = 1;

      while(attempt <= 5) {
         try {
            s3Client.doesBucketExistV2(bucket);
            break;
         } catch (SdkClientException var7) {
            if (!(var7.getCause() instanceof UnknownHostException)) {
               throw var7;
            }

            if (attempt >= 5) {
               LOG.debug("UnknownHostException connecting to S3 - exceeded {} of 5 attempts, giving up", attempt);
               throw var7;
            }

            int sleepTime = 3 * attempt;
            LOG.debug("UnknownHostException connecting to S3 - attempt {} of 5, will retry in {} seconds", attempt, sleepTime);

            try {
               Thread.sleep((long)sleepTime * 1000L);
            } catch (InterruptedException var6) {
               Thread.currentThread().interrupt();
            }

            ++attempt;
         }
      }

   }

   protected void destroyConnection() {
      S3ConnectionCreator.destroyS3Client(this.s3Client);
   }
}
