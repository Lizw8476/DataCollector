package com.streamsets.datacollector.lib.emr;

import com.amazonaws.SdkBaseException;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.event.ProgressEvent;
import com.amazonaws.event.ProgressListener;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.amazonaws.services.s3.transfer.TransferManager;
import com.amazonaws.services.s3.transfer.TransferManagerBuilder;
import com.google.common.base.Preconditions;
import com.streamsets.datacollector.util.EmrClusterConfig;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class S3Manager implements Closeable {
   private static final Logger LOG = LoggerFactory.getLogger(S3Manager.class);
   private EmrClusterConfig pipelineEmrConfigs;
   private String pipelineId;
   private String uniquePrefix;
   private List filesToUpload;
   private final AmazonS3 s3Client;
   private final TransferManager s3TransferManager;

   S3Manager(EmrClusterConfig pipelineEmrConfigs, String pipelineId, String uniquePrefix, List filesToUpload) {
      this.pipelineEmrConfigs = pipelineEmrConfigs;
      this.pipelineId = pipelineId;
      this.uniquePrefix = uniquePrefix;
      this.filesToUpload = filesToUpload;
      this.s3Client = this.getS3Client();
      int uploadThreads = Integer.parseInt(System.getProperty("sdc.emr.s3.uploadThreads", "5"));
      this.s3TransferManager = TransferManagerBuilder.standard().withS3Client(this.s3Client).withMultipartUploadThreshold(10485760L).withMinimumUploadPartSize(10485760L).withExecutorFactory(() -> {
         return Executors.newFixedThreadPool(uploadThreads);
      }).withShutDownThreadPools(true).build();
   }

   public void close() {
      this.s3TransferManager.shutdownNow();
   }

   public TransferManager getS3TransferManager() {
      return this.s3TransferManager;
   }

   public List upload() throws IOException {
      Preconditions.checkState(this.filesToUpload != null, "filesToUpload must be set");
      Preconditions.checkState(!this.filesToUpload.isEmpty(), "filesToUpload cannot be empty");
      List s3Uris = new ArrayList();
      Iterator var2 = this.filesToUpload.iterator();

      while(var2.hasNext()) {
         File file = (File)var2.next();
         s3Uris.add(this.uploadToS3(file.getName(), file));
      }

      return s3Uris;
   }

   public void delete() {
      String bucket = this.getBucket(this.pipelineEmrConfigs.getS3StagingUri());
      String path = this.getPath(this.pipelineEmrConfigs.getS3StagingUri()) + "/" + this.pipelineId + "/" + this.uniquePrefix;
      this.s3Client.listObjects(bucket, path).getObjectSummaries().forEach((os) -> {
         this.s3Client.deleteObject(bucket, os.getKey());
      });
   }

   String getBucket(String s3Uri) {
      Preconditions.checkArgument(s3Uri.startsWith("s3://"), "s3Uri must begin with 's3://'");
      String s3Location = s3Uri.substring("s3://".length());
      int firstPath = s3Location.indexOf("/");
      return firstPath == -1 ? s3Location : s3Location.substring(0, firstPath);
   }

   String getPath(String s3Uri) {
      Preconditions.checkArgument(s3Uri.startsWith("s3://"), "s3Uri must begin with 's3://'");
      String s3Location = s3Uri.substring("s3://".length());
      int firstPath = s3Location.indexOf("/");
      return firstPath == -1 ? "" : s3Location.substring(firstPath + 1);
   }

   private AmazonS3 getS3Client() {
      AWSCredentialsProvider credentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(this.pipelineEmrConfigs.getAccessKey(), this.pipelineEmrConfigs.getSecretKey()));
      AmazonS3 s3Client = (AmazonS3)((AmazonS3ClientBuilder)((AmazonS3ClientBuilder)AmazonS3ClientBuilder.standard().withRegion(this.pipelineEmrConfigs.getUserRegion())).withCredentials(credentialsProvider)).build();
      return s3Client;
   }

   String uploadToS3(String name, File file) throws IOException {
      final long start = System.currentTimeMillis();
      final long fileLength = file.length() / 1000000L;
      String bucket = this.getBucket(this.pipelineEmrConfigs.getS3StagingUri());
      String path = this.getPath(this.pipelineEmrConfigs.getS3StagingUri()) + "/" + this.pipelineId + "/" + this.uniquePrefix;
      final String s3Uri = "s3://" + bucket + "/" + path + "/" + name;

      try {
         PutObjectRequest putObjectRequest = new PutObjectRequest(bucket, path + "/" + name, file);
         putObjectRequest.setGeneralProgressListener(new ProgressListener() {
            long counter;
            long tick = -1L;

            public void progressChanged(ProgressEvent progressEvent) {
               this.counter += progressEvent.getBytesTransferred();
               if (this.counter / 100000000L > this.tick) {
                  ++this.tick;
                  S3Manager.LOG.debug("Uploading '{}' {}/{} MB, {} secs", new Object[]{s3Uri, this.counter / 1000000L, fileLength, (System.currentTimeMillis() - start) / 1000L});
               }

            }
         });
         this.getS3TransferManager().upload(putObjectRequest).waitForCompletion();
         LOG.info("Uploaded file at: {}", s3Uri);
         return s3Uri;
      } catch (InterruptedException | SdkBaseException var11) {
         throw new IOException(var11);
      }
   }

   public static class Builder {
      private EmrClusterConfig pipelineEmrConfigs;
      private String pipelineId;
      private List filesToUpload;
      private String uniquePrefix;

      public Builder setPipelineEmrConfigs(EmrClusterConfig pipelineEmrConfigs) {
         this.pipelineEmrConfigs = pipelineEmrConfigs;
         return this;
      }

      public Builder setPipelineId(String pipelineId) {
         this.pipelineId = pipelineId;
         return this;
      }

      public Builder setFilesToUpload(List filesToUpload) {
         this.filesToUpload = filesToUpload;
         return this;
      }

      public Builder setUniquePrefix(String uniquePrefix) {
         this.uniquePrefix = uniquePrefix;
         return this;
      }

      public S3Manager build() {
         Preconditions.checkState(this.pipelineEmrConfigs != null, "pipelineEmrConfigs must be set");
         Preconditions.checkState(this.pipelineId != null, "pipelineId must be set");
         Preconditions.checkState(this.uniquePrefix != null, "uniquePrefix must be set");
         return new S3Manager(this.pipelineEmrConfigs, this.pipelineId, this.uniquePrefix, this.filesToUpload);
      }
   }
}
