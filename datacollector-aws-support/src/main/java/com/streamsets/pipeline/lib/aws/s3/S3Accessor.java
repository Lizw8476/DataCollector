package com.streamsets.pipeline.lib.aws.s3;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.InstanceProfileCredentialsProvider;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.client.builder.ExecutorFactory;
import com.amazonaws.event.ProgressEvent;
import com.amazonaws.event.ProgressListener;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3Client;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.ObjectTagging;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.amazonaws.services.s3.model.SSEAlgorithm;
import com.amazonaws.services.s3.model.Tag;
import com.amazonaws.services.s3.transfer.TransferManager;
import com.amazonaws.services.s3.transfer.TransferManagerBuilder;
import com.amazonaws.services.s3.transfer.Upload;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.aws.Errors;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.io.Closeable;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class S3Accessor implements Closeable {
   private static final Logger LOG = LoggerFactory.getLogger(S3Accessor.class);
   private static final int TAGS_MAX_SIZE = 10;
   private final CredentialsConfigs credentialConfigs;
   private final ConnectionConfigs connectionConfigs;
   private final TransferManagerConfigs transferManagerConfigs;
   private final SseConfigs sseConfigs;
   private final List tags;
   private final boolean useInstanceProfile;
   private AWSCredentialsProvider credentialsProvider;
   private AmazonS3Client s3Client;
   private TransferManager transferManager;
   private EncryptionMetadataBuilder encryptionMetadataBuilder;

   public static Builder builder() {
      return new Builder();
   }

   S3Accessor(CredentialsConfigs credentialConfigs, ConnectionConfigs connectionConfigs, TransferManagerConfigs transferManagerConfigs, SseConfigs sseConfigs, Map tags, boolean useInstanceProfile) {
      this.credentialConfigs = credentialConfigs;
      this.connectionConfigs = connectionConfigs;
      this.transferManagerConfigs = transferManagerConfigs;
      this.sseConfigs = sseConfigs;
      this.tags = getTagsList(tags);
      this.useInstanceProfile = useInstanceProfile;
   }

   public void init() {
      this.credentialsProvider = this.createCredentialsProvider();
      this.s3Client = this.createS3Client();
      if (this.transferManagerConfigs != null) {
         this.transferManager = this.createTransferManager(this.getS3Client());
      }

      this.encryptionMetadataBuilder = this.createEncryptionMetadataBuilder();
      this.checkTags();
   }

   public AWSCredentialsProvider getCredentialsProvider() {
      return this.credentialsProvider;
   }

   public AmazonS3Client getS3Client() {
      return this.s3Client;
   }

   boolean hasTransferManager() {
      return this.transferManager != null;
   }

   public TransferManager getTransferManager() {
      Utils.checkState(this.hasTransferManager(), "transferManager not available");
      return this.transferManager;
   }

   public EncryptionMetadataBuilder getEncryptionMetadataBuilder() {
      return this.encryptionMetadataBuilder;
   }

   public Uploader getUploader() {
      Utils.checkState(this.hasTransferManager(), "transferManager not available");
      return (bucket, key, is) -> {
         Utils.checkNotNull(bucket, "bucket");
         Utils.checkNotNull(key, "key");
         Utils.checkNotNull(is, "is");
         PutObjectRequest putObjectRequest = new PutObjectRequest(bucket, key, is, this.getEncryptionMetadataBuilder().build());
         if (!this.tags.isEmpty()) {
            putObjectRequest.setTagging(new ObjectTagging(this.tags));
         }

         Upload upload = this.getTransferManager().upload(putObjectRequest);
         upload.addProgressListener(new UploaderProgressListener(bucket + key));
         return upload;
      };
   }

   private void checkTags() {
      if (this.tags.size() > 10) {
         throw new StageException(Errors.AWS_02, new Object[]{10, this.tags.size()});
      }
   }

   private static List getTagsList(Map<String, String> tagsMap) {
      List<Tag> tagsList = new ArrayList();
      if (tagsMap != null) {
         tagsMap.forEach((k, v) -> {
            if (!k.isEmpty() && !v.isEmpty()) {
               tagsList.add(new Tag(k, v));
            }

         });
      }

      return tagsList;
   }

   public void close() {
      if (this.hasTransferManager()) {
         this.getTransferManager().shutdownNow();
         this.transferManager = null;
      }

      if (this.getS3Client() != null) {
         this.getS3Client().shutdown();
         this.s3Client = null;
      }

      this.credentialsProvider = null;
      this.encryptionMetadataBuilder = null;
   }

   AWSCredentialsProvider createCredentialsProvider() {
      AWSCredentialsProvider awsCredentialsProvider = null;
      CredentialValue accessKey = this.credentialConfigs.getAccessKey();
      CredentialValue secretKey = this.credentialConfigs.getSecretKey();
      if (accessKey != null && secretKey != null) {
         String accessKeyString = accessKey.get();
         String secretKeyString = secretKey.get();
         if (accessKeyString != null && !accessKeyString.isEmpty() && secretKeyString != null && !secretKeyString.isEmpty()) {
            awsCredentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKeyString, secretKeyString));
         }
      } else if (this.useInstanceProfile) {
         awsCredentialsProvider = new InstanceProfileCredentialsProvider(false);
      }

      return (AWSCredentialsProvider)awsCredentialsProvider;
   }

   ClientConfiguration createClientConfiguration() {
      ClientConfiguration clientConfig = new ClientConfiguration();
      clientConfig.setUseTcpKeepAlive(true);
      clientConfig.setConnectionTimeout(this.connectionConfigs.getConnectionTimeoutMillis());
      clientConfig.setSocketTimeout(this.connectionConfigs.getSocketTimeoutMillis());
      clientConfig.withMaxErrorRetry(this.connectionConfigs.getMaxErrorRetry());
      if (this.connectionConfigs.isProxyEnabled()) {
         clientConfig.setProxyHost(this.connectionConfigs.getProxyHost());
         clientConfig.setProxyPort(this.connectionConfigs.getProxyPort());
         if (this.connectionConfigs.isProxyAuthenticationEnabled()) {
            clientConfig.setProxyUsername(this.connectionConfigs.getProxyUser().get());
            clientConfig.setProxyPassword(this.connectionConfigs.getProxyPassword().get());
         }
      }

      return clientConfig;
   }

   AmazonS3ClientBuilder createAmazonS3ClientBuilder() {
      return AmazonS3ClientBuilder.standard();
   }

   AmazonS3Client createS3Client() {
      AmazonS3ClientBuilder builder = (AmazonS3ClientBuilder)((AmazonS3ClientBuilder)((AmazonS3ClientBuilder)this.createAmazonS3ClientBuilder().withClientConfiguration(this.createClientConfiguration())).withChunkedEncodingDisabled(this.connectionConfigs.isChunkedEncodingEnabled())).withPathStyleAccessEnabled(true);
      AWSCredentialsProvider awsCredentialsProvider = this.getCredentialsProvider();
      if (awsCredentialsProvider != null) {
         builder.withCredentials(awsCredentialsProvider);
      }

      String region = this.connectionConfigs.getRegion() != null && !this.connectionConfigs.getRegion().isEmpty() ? this.connectionConfigs.getRegion() : null;
      if (this.connectionConfigs.isUseEndpoint()) {
         builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.connectionConfigs.getEndpoint(), region));
      } else if (region != null) {
         builder.withRegion(this.connectionConfigs.getRegion());
      } else {
         builder.withRegion(AwsRegion.US_WEST_1.getId());
         builder.withForceGlobalBucketAccessEnabled(true);
      }

      return (AmazonS3Client)builder.build();
   }

   ExecutorFactory createExecutorFactory(int threads) {
      return () -> {
         return Executors.newFixedThreadPool(threads);
      };
   }

   TransferManagerBuilder createTransferManagerBuilder() {
      return TransferManagerBuilder.standard();
   }

   TransferManager createTransferManager(AmazonS3 s3Client) {
      return this.createTransferManagerBuilder().withS3Client(s3Client).withExecutorFactory(this.createExecutorFactory(this.transferManagerConfigs.getThreads())).withShutDownThreadPools(true).withMinimumUploadPartSize(this.transferManagerConfigs.getMinimumUploadPartSize()).withMultipartUploadThreshold(this.transferManagerConfigs.getMultipartUploadThreshold()).build();
   }

   public EncryptionMetadataBuilder createEncryptionMetadataBuilder() {
      return () -> {
         ObjectMetadata metadata = null;
         if (this.sseConfigs != null) {
            switch (this.sseConfigs.getEncryption()) {
               case NONE:
                  metadata = null;
                  break;
               case S3:
                  metadata = new ObjectMetadata();
                  metadata.setSSEAlgorithm(SSEAlgorithm.AES256.getAlgorithm());
                  break;
               case KMS:
                  metadata = new ObjectMetadata();
                  metadata.setSSEAlgorithm(SSEAlgorithm.KMS.getAlgorithm());
                  metadata.setHeader("x-amz-server-side-encryption-aws-kms-key-id", this.sseConfigs.getKmsKeyId().get());
                  Map encryptionContext = this.sseConfigs.getEncryptionContext();
                  if (encryptionContext != null && !encryptionContext.isEmpty()) {
                     Map plainEncryptionContext = new HashMap();
                     Iterator var4 = encryptionContext.entrySet().iterator();

                     while(var4.hasNext()) {
                        Map.Entry entry = (Map.Entry)var4.next();
                        if (entry.getKey() != null && !((String)entry.getKey()).isEmpty()) {
                           plainEncryptionContext.put((String)entry.getKey(), ((CredentialValue)entry.getValue()).get());
                        }
                     }

                     if (!plainEncryptionContext.isEmpty()) {
                        try {
                           String json = (new ObjectMapper()).writeValueAsString(plainEncryptionContext);
                           String bas64Json = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
                           metadata.setHeader("x-amz-server-side-encryption-context", bas64Json);
                        } catch (JsonProcessingException var6) {
                           throw new StageException(Errors.AWS_01, new Object[]{var6});
                        }
                     }
                  }
                  break;
               case CUSTOMER:
                  metadata = new ObjectMetadata();
                  metadata.setSSECustomerAlgorithm(SSEAlgorithm.AES256.getAlgorithm());
                  metadata.setHeader("x-amz-server-side-encryption-customer-key", this.sseConfigs.getCustomerKey().get());
                  metadata.setHeader("x-amz-copy-source-server-side-encryption-customer-key-MD5", this.sseConfigs.getCustomerKeyMd5().get());
                  break;
               default:
                  throw new IllegalArgumentException(String.format("Invalid encryption option '%s'", this.sseConfigs.getEncryption()));
            }
         }

         return metadata;
      };
   }

   public static class Builder {
      private CredentialsConfigs credentialConfigs;
      private ConnectionConfigs connectionConfigs;
      private TransferManagerConfigs transferManagerConfigs;
      private SseConfigs sseConfigs;
      private Map tags;
      private boolean useInstanceProfile;

      private Builder() {
         this.useInstanceProfile = false;
      }

      public Builder setCredentialConfigs(CredentialsConfigs credentialConfigs) {
         this.credentialConfigs = credentialConfigs;
         return this;
      }

      public Builder setConnectionConfigs(ConnectionConfigs connectionConfigs) {
         this.connectionConfigs = connectionConfigs;
         return this;
      }

      public Builder setTransferManagerConfigs(TransferManagerConfigs transferManagerConfigs) {
         this.transferManagerConfigs = transferManagerConfigs;
         return this;
      }

      public Builder setSseConfigs(SseConfigs sseConfigs) {
         this.sseConfigs = sseConfigs;
         return this;
      }

      public Builder setTags(Map tags) {
         this.tags = tags;
         return this;
      }

      public Builder setUseInstanceProfile(boolean useInstanceProfile) {
         this.useInstanceProfile = useInstanceProfile;
         return this;
      }

      public S3Accessor build() {
         Utils.checkNotNull(this.credentialConfigs, "credentialConfigs");
         Utils.checkNotNull(this.connectionConfigs, "connectionConfigs");
         return new S3Accessor(this.credentialConfigs, this.connectionConfigs, this.transferManagerConfigs, this.sseConfigs, this.tags, this.useInstanceProfile);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }

   public interface EncryptionMetadataBuilder {
      ObjectMetadata build();
   }

   public interface Uploader {
      Upload upload(String var1, String var2, InputStream var3);
   }

   static class UploaderProgressListener implements ProgressListener {
      private final String object;

      public UploaderProgressListener(String object) {
         this.object = object;
      }

      public void progressChanged(ProgressEvent progressEvent) {
         switch (progressEvent.getEventType()) {
            case TRANSFER_STARTED_EVENT:
               S3Accessor.LOG.debug("Started uploading object {} into Amazon S3", this.object);
               break;
            case TRANSFER_COMPLETED_EVENT:
               S3Accessor.LOG.debug("Completed uploading object {} into Amazon S3", this.object);
               break;
            case TRANSFER_FAILED_EVENT:
               S3Accessor.LOG.warn("Failed uploading object {} into Amazon S3", this.object);
         }

      }
   }
}
