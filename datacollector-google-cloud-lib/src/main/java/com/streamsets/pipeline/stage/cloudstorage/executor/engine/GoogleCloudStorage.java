package com.streamsets.pipeline.stage.cloudstorage.executor.engine;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.CopyWriter;
import com.google.cloud.storage.Storage;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.cloudstorage.executor.entity.BlobObject;
import com.streamsets.pipeline.stage.cloudstorage.executor.property.Errors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GoogleCloudStorage {
   private static final Logger LOG = LoggerFactory.getLogger(GoogleCloudStorage.class);
   private final Storage storage;

   public GoogleCloudStorage(Storage googleCloudStorage) {
      this.storage = googleCloudStorage;
   }

   public void createObject(BlobObject objectBlob) throws OnRecordErrorException {
      try {
         BlobId blobId = BlobId.of(objectBlob.getBucket(), objectBlob.getObject());
         BlobInfo blobInfo = BlobInfo.newBuilder(blobId).build();
         Blob blob = this.storage.create(blobInfo, objectBlob.getContent().getBytes(), new Storage.BlobTargetOption[0]);
         if (objectBlob.getMetadata() != null && !objectBlob.getMetadata().isEmpty()) {
            blob.toBuilder().setMetadata(objectBlob.getMetadata()).build().update(new Storage.BlobTargetOption[0]);
         }

      } catch (Exception var5) {
         LOG.error(Utils.format(Errors.GCSE_011.getMessage(), new Object[]{objectBlob, var5.getMessage(), var5}));
         throw new OnRecordErrorException(Errors.GCSE_011, new Object[]{objectBlob, var5.getMessage()});
      }
   }

   public void copyObject(BlobObject sourceObjectBlob, BlobObject targetObjectBlob) throws OnRecordErrorException {
      try {
         Blob sourceBlob = this.storage.get(sourceObjectBlob.getBucket(), sourceObjectBlob.getObject(), new Storage.BlobGetOption[0]);
         CopyWriter copyWriter = sourceBlob.copyTo(targetObjectBlob.getBucket(), targetObjectBlob.getObject(), new Blob.BlobSourceOption[0]);
         Blob targetBlob = copyWriter.getResult();
         if (sourceObjectBlob.getMetadata() != null && !sourceObjectBlob.getMetadata().isEmpty()) {
            targetBlob.toBuilder().setMetadata(sourceObjectBlob.getMetadata()).build().update(new Storage.BlobTargetOption[0]);
         }

      } catch (Exception var6) {
         LOG.error(Utils.format(Errors.GCSE_012.getMessage(), new Object[]{sourceObjectBlob, targetObjectBlob, var6.getMessage()}), var6);
         throw new OnRecordErrorException(Errors.GCSE_012, new Object[]{sourceObjectBlob, targetObjectBlob, var6.getMessage()});
      }
   }

   public void moveObject(BlobObject sourceObjectBlob, BlobObject targetObjectBlob) throws OnRecordErrorException {
      try {
         Blob sourceBlob = this.storage.get(sourceObjectBlob.getBucket(), sourceObjectBlob.getObject(), new Storage.BlobGetOption[0]);
         CopyWriter copyWriter = sourceBlob.copyTo(targetObjectBlob.getBucket(), targetObjectBlob.getObject(), new Blob.BlobSourceOption[0]);
         Blob targetBlob = copyWriter.getResult();
         if (sourceObjectBlob.getMetadata() != null && !sourceObjectBlob.getMetadata().isEmpty()) {
            targetBlob.toBuilder().setMetadata(sourceObjectBlob.getMetadata()).build().update(new Storage.BlobTargetOption[0]);
         }

         if (!sourceBlob.delete(new Blob.BlobSourceOption[0])) {
            LOG.error(Utils.format(Errors.GCSE_015.getMessage(), new Object[]{sourceObjectBlob}));
            throw new OnRecordErrorException(Errors.GCSE_015, new Object[]{sourceObjectBlob});
         }
      } catch (Exception var6) {
         LOG.error(Utils.format(Errors.GCSE_013.getMessage(), new Object[]{sourceObjectBlob, targetObjectBlob, var6.getMessage()}), var6);
         throw new OnRecordErrorException(Errors.GCSE_013, new Object[]{sourceObjectBlob, targetObjectBlob, var6.getMessage()});
      }
   }

   public void changeObject(BlobObject objectBlob) throws OnRecordErrorException {
      try {
         Blob blob = this.storage.get(objectBlob.getBucket(), objectBlob.getObject(), new Storage.BlobGetOption[0]);
         blob.toBuilder().setMetadata(objectBlob.getMetadata()).build().update(new Storage.BlobTargetOption[0]);
      } catch (Exception var3) {
         LOG.error(Utils.format(Errors.GCSE_014.getMessage(), new Object[]{objectBlob, var3.getMessage(), var3}));
         throw new OnRecordErrorException(Errors.GCSE_014, new Object[]{objectBlob, var3.getMessage()});
      }
   }
}
