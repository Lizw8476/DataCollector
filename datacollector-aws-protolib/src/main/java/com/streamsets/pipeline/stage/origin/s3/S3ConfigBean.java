package com.streamsets.pipeline.stage.origin.s3;

import com.amazonaws.SdkClientException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.AmazonS3Exception;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@LimitedPrivate
@Unstable
public class S3ConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(S3ConfigBean.class);
   public static final String S3_CONFIG_BEAN_PREFIX = "s3ConfigBean.";
   public static final String S3_CONFIG_PREFIX = "s3ConfigBean.s3Config.";
   public static final String S3_CONFIG_CREDS_PREFIX = "s3ConfigBean.s3Config.connection.awsConfig.";
   public static final String S3_SSE_CONFIG_PREFIX = "s3ConfigBean.sseConfig.";
   public static final String S3_DATA_FORMAT_CONFIG_PREFIX = "s3ConfigBean.dataFormatConfig.";
   public static final String S3_FILE_CONFIG_PREFIX = "s3ConfigBean.s3FileConfig.";
   public static final String BASIC_CONFIG_PREFIX = "s3ConfigBean.basicConfig.";
   public static final String POST_PROCESSING_CONFIG_PREFIX = "s3ConfigBean.postProcessingConfig.";
   public static final String ERROR_CONFIG_PREFIX = "s3ConfigBean.errorConfig.";
   @ConfigDefBean(
      groups = {"S3"}
   )
   public BasicConfig basicConfig;
   @ConfigDefBean(
      groups = {"SSE"}
   )
   public S3SSEConfigBean sseConfig;
   @ConfigDefBean(
      groups = {"ERROR_HANDLING"}
   )
   public S3ErrorConfig errorConfig;
   @ConfigDefBean(
      groups = {"POST_PROCESSING"}
   )
   public S3PostProcessingConfig postProcessingConfig;
   @ConfigDefBean(
      groups = {"S3"}
   )
   public S3FileConfig s3FileConfig;
   @ConfigDefBean(
      groups = {"S3", "ADVANCED"}
   )
   public S3ConnectionSourceConfig s3Config;
   @ConfigDef(
      required = true,
      label = "Include Metadata",
      type = Type.BOOLEAN,
      defaultValue = "false",
      description = "Select to include object metadata in record header attributes",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "S3"
   )
   public boolean enableMetaData = false;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of parallel threads to read data",
      displayPosition = 60,
      group = "ADVANCED",
      displayMode = DisplayMode.ADVANCED,
      min = 1L
   )
   public int numberOfThreads = 1;

   public void init(Stage.Context context, List issues) {
      this.s3FileConfig.init(context, issues);
      this.basicConfig.init(context, Groups.S3.name(), "s3ConfigBean.basicConfig.", issues);
      this.s3Config.init(context, "s3ConfigBean.s3Config.", issues, -1);
      this.errorConfig.errorPrefix = AWSUtil.normalizePrefix(this.errorConfig.errorPrefix, this.s3Config.delimiter);
      this.postProcessingConfig.postProcessPrefix = AWSUtil.normalizePrefix(this.postProcessingConfig.postProcessPrefix, this.s3Config.delimiter);
      if (this.s3Config.getS3Client() != null) {
         this.validateBucket(context, issues, this.s3Config.getS3Client(), this.s3Config.bucket, Groups.S3.name(), "s3ConfigBean.s3Config.bucket");
         this.postProcessingConfig.postProcessBucket = this.validatePostProcessing(context, this.postProcessingConfig.postProcessing, this.postProcessingConfig.archivingOption, this.postProcessingConfig.postProcessBucket, this.postProcessingConfig.postProcessPrefix, Groups.POST_PROCESSING.name(), "s3ConfigBean.postProcessingConfig.postProcessBucket", "s3ConfigBean.postProcessingConfig.postProcessPrefix", issues);
         if (this.errorConfig.errorHandlingOption == PostProcessingOptions.NONE) {
            if (this.postProcessingConfig.postProcessing != PostProcessingOptions.NONE) {
               issues.add(context.createConfigIssue(Groups.ERROR_HANDLING.name(), "s3ConfigBean.errorConfig.errorHandlingOption", Errors.S3_SPOOLDIR_07, new Object[]{this.errorConfig.errorHandlingOption, this.postProcessingConfig.postProcessing}));
            }
         } else {
            this.errorConfig.errorBucket = this.validatePostProcessing(context, this.errorConfig.errorHandlingOption, this.errorConfig.archivingOption, this.errorConfig.errorBucket, this.errorConfig.errorPrefix, Groups.ERROR_HANDLING.name(), "s3ConfigBean.errorConfig.errorBucket", "s3ConfigBean.errorConfig.errorPrefix", issues);
         }

         if (issues.isEmpty()) {
            this.s3Config.validateConnection(context, "s3ConfigBean.", this.s3FileConfig.prefixPattern, issues);
         }
      }

   }

   private String validatePostProcessing(Stage.Context context, PostProcessingOptions postProcessingOptions, S3ArchivingOption s3ArchivingOption, String postProcessBucket, String postProcessFolder, String groupName, String bucketConfig, String prefixConfig, List issues) {
      if (postProcessingOptions == PostProcessingOptions.ARCHIVE) {
         if (s3ArchivingOption == S3ArchivingOption.MOVE_TO_BUCKET) {
            this.validateBucket(context, issues, this.s3Config.getS3Client(), postProcessBucket, groupName, bucketConfig);
            if (postProcessBucket != null && !postProcessBucket.isEmpty() && postProcessBucket.equals(this.s3Config.bucket)) {
               this.validatePostProcessingPrefix(context, postProcessBucket, postProcessFolder, groupName, prefixConfig, issues);
            }
         }

         if (s3ArchivingOption == S3ArchivingOption.MOVE_TO_PREFIX) {
            postProcessBucket = this.s3Config.bucket;
            this.validatePostProcessingPrefix(context, postProcessBucket, postProcessFolder, groupName, prefixConfig, issues);
         }
      }

      return postProcessBucket;
   }

   public void destroy() {
      this.s3Config.destroy();
   }

   private void validateBucket(Stage.Context context, List issues, AmazonS3 s3Client, String bucket, String groupName, String configName) {
      try {
         if (bucket != null && !bucket.isEmpty()) {
            if (!s3Client.doesBucketExistV2(bucket)) {
               issues.add(context.createConfigIssue(groupName, configName, com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_12, new Object[]{bucket}));
            }
         } else {
            issues.add(context.createConfigIssue(groupName, configName, com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_11, new Object[0]));
         }
      } catch (AmazonS3Exception var9) {
         if (var9.getErrorCode().contains("InvalidAccessKeyId")) {
            LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_03, var9, new Object[]{var9.getMessage()}));
            issues.add(context.createConfigIssue(groupName, "s3ConfigBean.s3Config.connection.awsConfig.awsAccessKeyId", com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_03, new Object[]{var9.getMessage()}));
         } else if (var9.getErrorCode().contains("SignatureDoesNotMatch")) {
            LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_04, var9, new Object[]{var9.getMessage()}));
            issues.add(context.createConfigIssue(groupName, "s3ConfigBean.s3Config.connection.awsConfig.awsSecretAccessKey", com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_04, new Object[]{var9.getMessage()}));
         } else {
            LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_10, var9, new Object[]{bucket, var9.getMessage()}));
            issues.add(context.createConfigIssue(groupName, configName, com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_10, new Object[]{bucket, var9.getMessage()}));
         }
      } catch (SdkClientException var10) {
         String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.debug(ErrorLogFormatter.formatException(com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_01, var10, new Object[]{errorInfo}));
         issues.add(context.createConfigIssue(groupName, configName, com.streamsets.pipeline.stage.common.s3.Errors.S3_COMMON_01, new Object[]{errorInfo}));
      }

   }

   private void validatePostProcessingPrefix(Stage.Context context, String postProcessBucket, String postProcessPrefix, String groupName, String configName, List issues) {
      if (postProcessPrefix != null && !postProcessPrefix.isEmpty()) {
         if ((postProcessBucket + this.s3Config.delimiter + postProcessPrefix).equals(this.s3Config.bucket + this.s3Config.delimiter + this.s3Config.commonPrefix)) {
            issues.add(context.createConfigIssue(groupName, configName, Errors.S3_SPOOLDIR_14, new Object[]{this.s3Config.bucket + this.s3Config.delimiter + this.s3Config.commonPrefix}));
         }
      } else {
         issues.add(context.createConfigIssue(groupName, configName, Errors.S3_SPOOLDIR_13, new Object[0]));
      }

   }
}
