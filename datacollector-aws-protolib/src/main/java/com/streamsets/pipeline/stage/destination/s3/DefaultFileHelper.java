package com.streamsets.pipeline.stage.destination.s3;

import com.amazonaws.services.s3.transfer.TransferManager;
import com.amazonaws.services.s3.transfer.Upload;
import com.amazonaws.util.StringUtils;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.api.service.dataformats.SdcRecordGeneratorService;
import com.streamsets.pipeline.stage.common.s3.FileHelper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.zip.GZIPOutputStream;

final class DefaultFileHelper extends FileHelper {
   private static final String GZIP_EXTENSION = ".gz";
   private static final String DOT = ".";
   private static final String HYPHEN = "-";
   private int fileCount = 0;
   private final boolean isErrorStage;
   private final int runnerId;
   private final S3TargetConfigBean s3TargetConfigBean;

   DefaultFileHelper(Target.Context context, S3TargetConfigBean s3TargetConfigBean, TransferManager transferManager, boolean isErrorStage) {
      super(context, s3TargetConfigBean.s3Config, s3TargetConfigBean.sseConfig, s3TargetConfigBean.addTags ? s3TargetConfigBean.tags : Collections.emptyMap(), transferManager);
      this.s3TargetConfigBean = s3TargetConfigBean;
      this.isErrorStage = isErrorStage;
      this.runnerId = context.getRunnerId();
   }

   private String getUniqueDateWithIncrementalFileName(String keyPrefix) {
      ++this.fileCount;
      StringBuilder fileName = new StringBuilder();
      fileName.append(keyPrefix).append(this.fileCount);
      if (this.s3TargetConfigBean.runnerIdInName) {
         fileName.append("-");
         fileName.append(String.format("%03d", this.runnerId));
      }

      if (!StringUtils.isNullOrEmpty(this.s3TargetConfigBean.fileNameSuffix)) {
         fileName.append(".");
         fileName.append(this.s3TargetConfigBean.fileNameSuffix);
      }

      if (this.s3TargetConfigBean.compress) {
         fileName.append(".gz");
      }

      return fileName.toString();
   }

   public List handle(Iterator recordIterator, String bucket, String keyPrefix) throws IOException, StageException {
      keyPrefix = keyPrefix + System.currentTimeMillis() + "-";
      List uploads = new ArrayList();
      List records = new ArrayList();
      ByRefByteArrayOutputStream bOut = new ByRefByteArrayOutputStream();
      OutputStream out = this.s3TargetConfigBean.compress ? new GZIPOutputStream(bOut) : bOut;
      DataGenerator generator;
      if (this.isErrorStage) {
         generator = ((SdcRecordGeneratorService)this.context.getService(SdcRecordGeneratorService.class)).getGenerator((OutputStream)out);
      } else {
         generator = ((DataFormatGeneratorService)this.context.getService(DataFormatGeneratorService.class)).getGenerator((OutputStream)out);
      }

      while(recordIterator.hasNext()) {
         Record currentRecord = (Record)recordIterator.next();

         try {
            generator.write(currentRecord);
            records.add(currentRecord);
         } catch (StageException var14) {
            this.errorRecordHandler.onError(new OnRecordErrorException(currentRecord, var14.getErrorCode(), var14.getParams()));
         } catch (IOException var15) {
            this.errorRecordHandler.onError(new OnRecordErrorException(currentRecord, Errors.S3_32, new Object[]{currentRecord.getHeader().getSourceId(), var15.toString(), var15}));
         }
      }

      generator.close();
      if (records.size() > 0) {
         String fileName = this.getUniqueDateWithIncrementalFileName(keyPrefix);
         EventRecord eventRecord = S3Events.S3_OBJECT_WRITTEN.create(this.context).with("bucket", bucket).with("objectKey", fileName).with("recordCount", (long)records.size()).create();
         ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(bOut.getInternalBuffer(), 0, bOut.size());
         Upload upload = this.doUpload(bucket, fileName, byteArrayInputStream, this.getObjectMetadata());
         uploads.add(new UploadMetadata(upload, bucket, records, ImmutableList.of(eventRecord)));
      }

      return uploads;
   }

   private static class ByRefByteArrayOutputStream extends ByteArrayOutputStream {
      private ByRefByteArrayOutputStream() {
      }

      byte[] getInternalBuffer() {
         return this.buf;
      }

      // $FF: synthetic method
      ByRefByteArrayOutputStream(Object x0) {
         this();
      }
   }
}
