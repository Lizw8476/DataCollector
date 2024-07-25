package com.streamsets.pipeline.stage.origin.s3;

import com.amazonaws.services.s3.model.AmazonS3Exception;
import com.amazonaws.services.s3.model.ListObjectsRequest;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.s3.S3ConnectionBaseConfig;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class S3ConnectionSourceConfig extends S3ConnectionBaseConfig {
   private static final Logger LOG = LoggerFactory.getLogger(S3ConnectionSourceConfig.class);
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Bucket",
      description = "DNS compatible bucket name.",
      displayPosition = 20,
      group = "#0"
   )
   public String bucket;

   public void validateConnection(Stage.Context context, String configPrefix, String prefixPattern, List issues) {
      try {
         if (AWSUtil.containsWildcard(prefixPattern)) {
            this.getS3Client().listObjects((new ListObjectsRequest(this.bucket, this.commonPrefix, null, this.delimiter, 1)).withEncodingType("url"));
         }
      } catch (AmazonS3Exception var8) {
         String awsConfigPrefix = configPrefix + "s3Config." + "connection.awsConfig.";
         if (var8.getStatusCode() == 403) {
            if (this.connection.awsConfig.credentialMode.equals(AWSCredentialMode.WITH_ANONYMOUS_CREDENTIALS)) {
               LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_05, var8, new Object[]{var8.getMessage()}));
               issues.add(context.createConfigIssue(Groups.S3.name(), awsConfigPrefix + "credentialMode", com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_05, new Object[]{var8.getMessage()}));
            } else if (this.connection.awsConfig.credentialMode.equals(AWSCredentialMode.WITH_CREDENTIALS)) {
               LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_02, var8, new Object[]{var8.getMessage()}));
               issues.add(context.createConfigIssue(Groups.S3.name(), awsConfigPrefix + "awsAccessKeyId", com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_02, new Object[]{var8.getMessage()}));
            } else {
               LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_02, var8, new Object[]{var8.getMessage()}));
               issues.add(context.createConfigIssue(Groups.S3.name(), awsConfigPrefix + "credentialMode", com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_02, new Object[]{var8.getMessage()}));
            }
         } else if (var8.getStatusCode() == 404) {
            LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_13, var8, new Object[]{this.commonPrefix + prefixPattern, var8.getMessage()}));
            issues.add(context.createConfigIssue(Groups.S3.name(), configPrefix + "s3FileConfig.prefixPattern", com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_13, new Object[]{this.commonPrefix + prefixPattern, var8.getMessage()}));
         } else {
            String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var8);
            LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_01, var8, new Object[]{errorInfo}));
            issues.add(context.createConfigIssue(Groups.S3.name(), null, com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_01, new Object[]{errorInfo}));
         }
      }

   }
}
