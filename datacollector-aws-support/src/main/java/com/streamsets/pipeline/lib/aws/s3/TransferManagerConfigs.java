package com.streamsets.pipeline.lib.aws.s3;

public interface TransferManagerConfigs {
   int getThreads();

   long getMinimumUploadPartSize();

   long getMultipartUploadThreshold();
}
