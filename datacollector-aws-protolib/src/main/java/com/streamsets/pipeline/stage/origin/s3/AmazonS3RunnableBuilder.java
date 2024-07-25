package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.PushSource;

public class AmazonS3RunnableBuilder {
   private PushSource.Context context;
   private int batchSize;
   private S3ConfigBean s3ConfigBean;
   private S3Spooler spooler;
   private AmazonS3Source amazonS3Source;
   private int threadNumber;

   public AmazonS3RunnableBuilder context(PushSource.Context context) {
      this.context = context;
      return this;
   }

   public AmazonS3RunnableBuilder batchSize(int batchSize) {
      this.batchSize = batchSize;
      return this;
   }

   public AmazonS3RunnableBuilder s3ConfigBean(S3ConfigBean s3ConfigBean) {
      this.s3ConfigBean = s3ConfigBean;
      return this;
   }

   public AmazonS3RunnableBuilder spooler(S3Spooler spooler) {
      this.spooler = spooler;
      return this;
   }

   public AmazonS3RunnableBuilder amazonS3Source(AmazonS3Source amazonS3Source) {
      this.amazonS3Source = amazonS3Source;
      return this;
   }

   public AmazonS3RunnableBuilder threadNumber(int threadNumber) {
      this.threadNumber = threadNumber;
      return this;
   }

   public AmazonS3Runnable build() {
      return new AmazonS3Runnable(this.context, this.batchSize, this.threadNumber, this.s3ConfigBean, this.spooler, this.amazonS3Source);
   }
}
