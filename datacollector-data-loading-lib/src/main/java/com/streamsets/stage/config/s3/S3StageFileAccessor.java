package com.streamsets.stage.config.s3;

import com.amazonaws.services.s3.model.GetObjectRequest;
import com.amazonaws.services.s3.model.ObjectListing;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.amazonaws.services.s3.transfer.Upload;
import com.amazonaws.services.s3.transfer.Transfer.TransferState;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.aws.s3.S3Accessor;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class S3StageFileAccessor extends StageFileAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(S3StageFileAccessor.class);
   private final S3Accessor accessor;
   private final S3Accessor.Uploader uploader;

   public S3StageFileAccessor(DataConfigs dataConfigs, StageConfigs stageConfigs, S3Accessor s3Accessor) {
      super(dataConfigs, stageConfigs);
      this.accessor = s3Accessor;
      this.uploader = s3Accessor.getUploader();
   }

   protected String upload(String stagePath, byte[] data, int offset, int len) throws StageException {
      String bucket = this.getStageConfig().getS3Bucket();
      String file = stagePath.contains(this.getStageConfig().getS3Prefix()) ? stagePath : this.getStageConfig().getS3Prefix() + stagePath;
      InputStream is = new ByteArrayInputStream(data, offset, len);
      LOG.debug("Uploading to bucket '{}' key file '{}' of '{}' MBs", new Object[]{bucket, file, data.length / 1000 / 1000 + 1});
      Upload upload = this.uploader.upload(bucket, file, is);

      try {
         upload.waitForCompletion();
      } catch (InterruptedException var10) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_02, new Object[]{var10});
      }

      if (upload.getState() == TransferState.Completed) {
         return stagePath;
      } else {
         throw new StageException(DataLoadingErrors.DATA_LOADING_03, new Object[]{upload.getState(), upload.getDescription()});
      }
   }

   protected File download(String stagePath) throws StageException {
      GetObjectRequest getObjectRequest = new GetObjectRequest(this.getStageConfig().getS3Bucket(), stagePath);
      File file = this.createTempFile("AWSStageFile").toFile();
      this.accessor.getS3Client().getObject(getObjectRequest, file);
      return file;
   }

   public List list(String prefix) throws StageException {
      List result = new ArrayList();
      ObjectListing objectListing = this.accessor.getS3Client().listObjects(this.getStageConfig().getS3Bucket(), this.getStageConfig().getS3Prefix() + prefix);
      boolean isTruncated = true;

      while(isTruncated) {
         Iterator var5 = objectListing.getObjectSummaries().iterator();

         while(var5.hasNext()) {
            S3ObjectSummary s3ObjectSummary = (S3ObjectSummary)var5.next();
            result.add(s3ObjectSummary.getKey());
         }

         isTruncated = objectListing.isTruncated();
         if (isTruncated) {
            objectListing = this.accessor.getS3Client().listNextBatchOfObjects(objectListing);
         }
      }

      return result;
   }

   public void remoteCleanUp(String stagedFile) {
      this.accessor.getS3Client().deleteObject(this.getStageConfig().getS3Bucket(), stagedFile);
   }
}
