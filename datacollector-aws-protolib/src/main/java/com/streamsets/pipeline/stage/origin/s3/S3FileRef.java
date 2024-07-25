package com.streamsets.pipeline.stage.origin.s3;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.io.fileref.AbstractFileRef;
import java.io.IOException;
import java.io.InputStream;

public final class S3FileRef extends AbstractFileRef {
   private final AmazonS3 s3Client;
   private final S3ObjectSummary s3ObjectSummary;
   private final boolean useSSE;
   private final CredentialValue customerKey;
   private final CredentialValue customerKeyMd5;
   private final Stage.Context context;

   public S3FileRef(AmazonS3 s3Client, S3ObjectSummary s3ObjectSummary, boolean useSSE, CredentialValue customerKey, CredentialValue customerKeyMd5, Stage.Context context, int bufferSize, boolean createMetrics, long totalSizeInBytes, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(ImmutableSet.of(InputStream.class), bufferSize, createMetrics, totalSizeInBytes, rateLimit, verifyChecksum, checksum, checksumAlgorithm);
      this.s3Client = s3Client;
      this.s3ObjectSummary = s3ObjectSummary;
      this.useSSE = useSSE;
      this.customerKey = customerKey;
      this.customerKeyMd5 = customerKeyMd5;
      this.context = context;
   }

   public AutoCloseable createInputStream(Class streamClassType) throws IOException {
      try {
         return AmazonS3Util.getObject(this.s3Client, this.s3ObjectSummary.getBucketName(), this.s3ObjectSummary.getKey(), this.useSSE, this.customerKey, this.customerKeyMd5, this.context).getObjectContent();
      } catch (StageException var3) {
         throw new IOException(var3);
      }
   }

   public String toString() {
      return "S3: Bucket='" + this.s3ObjectSummary.getBucketName() + ", ObjectKey='" + this.s3ObjectSummary.getKey() + "'";
   }

   public static final class Builder extends AbstractFileRef.Builder {
      private S3ObjectSummary s3ObjectSummary;
      private AmazonS3 s3Client;
      private boolean useSSE;
      private CredentialValue customerKey;
      private CredentialValue customerKeyMd5;
      private Stage.Context context;

      public Builder s3Client(AmazonS3 s3Client) {
         this.s3Client = s3Client;
         return this;
      }

      public Builder s3ObjectSummary(S3ObjectSummary s3ObjectSummary) {
         this.s3ObjectSummary = s3ObjectSummary;
         return this;
      }

      public Builder useSSE(boolean useSSE) {
         this.useSSE = useSSE;
         return this;
      }

      public Builder customerKey(CredentialValue customerKey) {
         this.customerKey = customerKey;
         return this;
      }

      public Builder customerKeyMd5(CredentialValue customerKeyMd5) {
         this.customerKeyMd5 = customerKeyMd5;
         return this;
      }

      public Builder context(Stage.Context context) {
         this.context = context;
         return this;
      }

      public S3FileRef build() {
         return new S3FileRef(this.s3Client, this.s3ObjectSummary, this.useSSE, this.customerKey, this.customerKeyMd5, this.context, this.bufferSize, this.createMetrics, this.totalSizeInBytes, this.rateLimit, this.verifyChecksum, this.checksum, this.checksumAlgorithm);
      }
   }
}
