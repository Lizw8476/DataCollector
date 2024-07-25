package com.streamsets.stage.config.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.aws.SseOption;
import com.streamsets.pipeline.lib.aws.s3.ConnectionConfigs;
import com.streamsets.pipeline.lib.aws.s3.CredentialsConfigs;
import com.streamsets.pipeline.lib.aws.s3.S3Accessor;
import com.streamsets.pipeline.lib.aws.s3.SseConfigs;
import com.streamsets.pipeline.lib.aws.s3.TransferManagerConfigs;
import com.streamsets.pipeline.stage.common.s3.AwsS3Connection;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.BaseStageConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class S3StageConfig extends BaseStageConfig implements CredentialsConfigs, ConnectionConfigs, SseConfigs, TransferManagerConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(S3StageConfig.class);
   private static final String STAGE_CONFIG_PATH = "config.s3Stage";
   private static final String BUCKET_PATH = "config.s3Stage.bucket";
   private static final String FILE_PREFIX_PATH = "config.s3Stage.filePrefix";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AWS_S3",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"#0", "#1"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public AwsS3Connection connection;
   @ConfigDef(
      required = true,
      label = "Bucket",
      type = Type.STRING,
      description = "Bucket name to stage the files to",
      displayPosition = -100,
      group = "#0"
   )
   public String bucket;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Uploading Threads",
      type = Type.NUMBER,
      defaultValue = "3",
      min = 0L,
      max = 100L,
      description = "Size of the thread pool for parallel uploads. If set to 0, destination uses the same number of threads as threads used by the pipeline.",
      displayPosition = 6000,
      group = "#1"
   )
   public int threads;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Minimum Upload Part Size (MB)",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 1L,
      max = 100L,
      description = "Minimum part size in megabytes for multipart uploads",
      displayPosition = 6005,
      group = "#1"
   )
   public int minimumUploadPartSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Multipart Upload Threshold (MB)",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 1L,
      max = 100L,
      description = "Minimum batch size in megabytes for the destination to use multipart uploads",
      displayPosition = 6010,
      group = "#1"
   )
   public int multipartUploadThreshold;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Encryption",
      type = Type.MODEL,
      defaultValue = "NONE",
      description = "Method that Amazon S3 uses to manage the encryption keys",
      displayPosition = 6015,
      group = "#1"
   )
   @ValueChooserModel(SseOptionChooserValues.class)
   public SseOption sseEncryption;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Encryption KMS ID",
      type = Type.CREDENTIAL,
      displayPosition = 6020,
      group = "#1",
      dependencies = {@Dependency(
   configName = "sseEncryption",
   triggeredByValues = {"KMS"}
)}
   )
   public CredentialValue kmsKeyId;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      label = "Encryption Context",
      type = Type.MODEL,
      displayPosition = 6025,
      group = "#1",
      dependencies = {@Dependency(
   configName = "sseEncryption",
   triggeredByValues = {"KMS"}
)}
   )
   @ListBeanModel
   public List<NamedCredentialValueConfig> encryptionContext;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Tags",
      description = "List of tags add to add to new objects created. Use object tagging to categorize storage. Each tag is a key-value pair",
      displayPosition = 6030,
      group = "#1"
   )
   @ListBeanModel
   public List<S3StageConfigTag> s3StageConfigTagList = new ArrayList();
   private Stage.Context context;
   private S3StageConfigContext s3StageConfigContext;
   private String region = "";

   public Map getTags() {
      return (Map)this.s3StageConfigTagList.stream().collect(Collectors.toMap((e) -> {
         return e.key;
      }, (e) -> {
         return e.value;
      }));
   }

   public String getS3Bucket() {
      return this.s3StageConfigContext.getBucket();
   }

   public String getS3Prefix() {
      return this.s3StageConfigContext.getKeyPrefix();
   }

   public CredentialValue getAccessKey() {
      return this.connection.awsConfig.awsAccessKeyId;
   }

   public CredentialValue getSecretKey() {
      return this.connection.awsConfig.awsSecretAccessKey;
   }

   public int getConnectionTimeoutMillis() {
      return this.connection.proxyConfig.connectionTimeout * 1000;
   }

   public int getSocketTimeoutMillis() {
      return this.connection.proxyConfig.socketTimeout * 1000;
   }

   public int getMaxErrorRetry() {
      return this.connection.proxyConfig.retryCount;
   }

   public boolean isChunkedEncodingEnabled() {
      return true;
   }

   public boolean isProxyEnabled() {
      return this.connection.proxyConfig.useProxy;
   }

   public String getProxyHost() {
      return this.connection.proxyConfig.proxyHost;
   }

   public int getProxyPort() {
      return this.connection.proxyConfig.proxyPort;
   }

   public boolean isProxyAuthenticationEnabled() {
      return !StringUtils.isEmpty(this.getProxyUser().get()) || !StringUtils.isEmpty(this.getProxyPassword().get());
   }

   public CredentialValue getProxyUser() {
      return this.connection.proxyConfig.proxyUser;
   }

   public CredentialValue getProxyPassword() {
      return this.connection.proxyConfig.proxyPassword;
   }

   public boolean isUseEndpoint() {
      return false;
   }

   public String getEndpoint() {
      return null;
   }

   public String getRegion() {
      return this.region;
   }

   public SseOption getEncryption() {
      return this.sseEncryption;
   }

   public Map getEncryptionContext() {
      return (Map)this.encryptionContext.stream().collect(Collectors.toMap((e) -> {
         return e.name;
      }, (e) -> {
         return e.value;
      }));
   }

   public CredentialValue getKmsKeyId() {
      return this.kmsKeyId;
   }

   public CredentialValue getCustomerKey() {
      throw new UnsupportedOperationException("SseConfigs.getCustomerKey() not yet supported");
   }

   public CredentialValue getCustomerKeyMd5() {
      throw new UnsupportedOperationException("SseConfigs.getCustomerKeyMd5() not yet supported");
   }

   public int getThreads() {
      return this.threads == 0 ? this.context.getRunnerCount() : this.threads;
   }

   public long getMinimumUploadPartSize() {
      return (long)(this.minimumUploadPartSize * 1000) * 1000L;
   }

   public long getMultipartUploadThreshold() {
      return (long)(this.multipartUploadThreshold * 1000) * 1000L;
   }

   public String[] extractBucketAndKeyPrefix(URI url) {
      String[] ret = new String[]{url.getAuthority(), url.getPath()};
      if (ret[1].startsWith("/")) {
         ret[1] = ret[1].substring(1);
      }

      if (!ret[1].isEmpty() && !ret[1].endsWith("/")) {
         ret[1] = ret[1] + "/";
      }

      return ret;
   }

   public List init(Stage.Context context, DataLoadingConfigs dataLoadingConfigs) {
      this.context = context;
      List issues = new ArrayList();
      String stageBucket = null;
      if (context.getRunnerId() == 0) {
         S3StageConfigContext.Builder s3StageConfigContextBuilder = S3StageConfigContext.builder();
         if (StringUtils.isEmpty(dataLoadingConfigs.getRegionId())) {
            if (this.connection.useRegion) {
               if (this.connection.region == AwsRegion.OTHER) {
                  this.region = this.connection.specifiedCustomRegion.toLowerCase();
               } else {
                  this.region = this.connection.region.getId();
               }
            }
         } else {
            this.region = dataLoadingConfigs.getRegionId();
         }

         try {
            if (this.bucket == null) {
               URI url = new URI(dataLoadingConfigs.getStageUrl());
               if (this.getConnectionScheme().startsWith(url.getScheme())) {
                  String[] arr = this.extractBucketAndKeyPrefix(url);
                  stageBucket = arr[0];
                  String keyPrefix = arr[1];
                  s3StageConfigContextBuilder.setBucket(stageBucket);
                  s3StageConfigContextBuilder.setKeyPrefix(keyPrefix);
               } else {
                  issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_04, new Object[]{"AWS S3", dataLoadingConfigs.getStageUrl()}));
               }
            } else {
               stageBucket = this.bucket;
               s3StageConfigContextBuilder.setBucket(stageBucket);
               s3StageConfigContextBuilder.setKeyPrefix(this.filePrefix);
            }
         } catch (Exception var12) {
            issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_05, new Object[]{dataLoadingConfigs.getStageUrl()}));
         }

         if (issues.isEmpty()) {
            LOG.debug("S3 TransferManager connection pool '{}' max connections", this.getThreads());
            S3Accessor s3Accessor = S3Accessor.builder().setCredentialConfigs(this).setConnectionConfigs(this).setTransferManagerConfigs(this).setSseConfigs(this).setTags(this.getTags()).setUseInstanceProfile(this.connection.awsConfig.credentialMode.equals(AWSCredentialMode.WITH_IAM_ROLES)).build();

            try {
               s3Accessor.init();

               try {
                  s3Accessor.getS3Client().getBucketLocation(stageBucket);
                  s3StageConfigContextBuilder.setS3Accessor(s3Accessor);
               } catch (Exception var10) {
                  issues.add(context.createConfigIssue("STAGE", "config.s3Stage.bucket", DataLoadingErrors.DATA_LOADING_06, new Object[]{var10}));
               }
            } catch (StageException var11) {
               issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_07, new Object[]{var11}));
            }
         }

         if (this.filePrefix.startsWith("/")) {
            issues.add(context.createConfigIssue("STAGE", "config.s3Stage.filePrefix", DataLoadingErrors.DATA_LOADING_08, new Object[0]));
         }

         if (issues.isEmpty()) {
            this.s3StageConfigContext = s3StageConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(S3StageConfigContext.class.getName(), this.s3StageConfigContext);
         }
      } else {
         this.s3StageConfigContext = (S3StageConfigContext)context.getStageRunnerSharedMap().get(S3StageConfigContext.class.getName());
         if (this.s3StageConfigContext == null) {
            issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_09, new Object[]{"S3 Stage Configuration Context"}));
         }
      }

      return issues;
   }

   public void destroy() {
      if (this.context.getRunnerId() == 0 && this.s3StageConfigContext != null) {
         S3Accessor s3Accessor = this.s3StageConfigContext.getS3Accessor();
         if (s3Accessor != null) {
            s3Accessor.close();
         }
      }

   }

   public String getStageUrl() {
      return String.format(this.getConnectionScheme(), this.getS3Bucket());
   }

   public StageFileAccessor getStageFileAccessor(DataConfigs dataConfigs) {
      return new S3StageFileAccessor(dataConfigs, this, this.s3StageConfigContext.getS3Accessor());
   }
}
