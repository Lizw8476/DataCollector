package com.streamsets.pipeline.stage.destination.s3;

import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.transfer.TransferManager;
import com.amazonaws.services.s3.transfer.Upload;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction;
import com.streamsets.pipeline.config.ChecksumAlgorithm;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;
import com.streamsets.pipeline.lib.io.fileref.FileRefStreamCloseEventHandler;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.stage.common.s3.FileHelper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class WholeFileHelper extends FileHelper {
   private final DataFormatGeneratorService generatorService;
   private static final String SIZE = "size";
   private static final Logger LOGGER = LoggerFactory.getLogger(WholeFileHelper.class);
   private final S3TargetConfigBean s3TargetConfigBean;

   WholeFileHelper(Target.Context context, S3TargetConfigBean s3TargetConfigBean, TransferManager transferManager, List configIssues) {
      super(context, s3TargetConfigBean.s3Config, s3TargetConfigBean.sseConfig, s3TargetConfigBean.addTags ? s3TargetConfigBean.tags : Collections.emptyMap(), transferManager);
      this.s3TargetConfigBean = s3TargetConfigBean;
      this.generatorService = (DataFormatGeneratorService)context.getService(DataFormatGeneratorService.class);
      this.init(configIssues);
   }

   public void init(List issues) {
      if (this.s3TargetConfigBean.compress) {
         issues.add(this.context.createConfigIssue(Groups.S3.name(), "s3TargetConfigBean.compress", Errors.S3_50, new Object[0]));
      }

   }

   private String getFileNameFromFileNameEL(String keyPrefix, Record record) throws StageException {
      return keyPrefix + this.generatorService.wholeFileFilename(record);
   }

   private void checkForWholeFileExistence(String bucket, String objectKey) throws OnRecordErrorException {
      boolean fileExists = this.s3TargetConfigBean.s3Config.getS3Client().doesObjectExist(bucket, objectKey);
      LOGGER.debug("Validating object existence for '{}' = {}", objectKey, fileExists);
      WholeFileExistsAction wholeFileExistsAction = this.generatorService.wholeFileExistsAction();
      if (fileExists && wholeFileExistsAction == WholeFileExistsAction.TO_ERROR) {
         throw new OnRecordErrorException(Errors.S3_51, new Object[]{objectKey});
      }
   }

   private EventRecord createEventRecordForFileTransfer(Record record, String bucket, String objectKey) {
      return WholeFileProcessedEvent.FILE_TRANSFER_COMPLETE_EVENT.create(this.context).with("sourceFileInfo", record.get("/fileInfo").getValueAsMap()).withStringMap("targetFileInfo", ImmutableMap.of("bucket", bucket, "objectKey", objectKey)).create();
   }

   public List handle(Iterator recordIterator, String bucket, String keyPrefix) throws IOException, StageException {
      List uploads = new ArrayList();
      if (recordIterator.hasNext()) {
         Record record = (Record)recordIterator.next();

         try {
            try {
               FileRefUtil.validateWholeFileRecord(record);
            } catch (IllegalArgumentException var12) {
               LOGGER.error("Validation Failed For Record: ", var12);
               throw new OnRecordErrorException(record, Errors.S3_52, new Object[]{var12});
            }

            String fileName = this.getFileNameFromFileNameEL(keyPrefix, record);
            this.checkForWholeFileExistence(bucket, fileName);
            FileRef fileRef = record.get("/fileRef").getValueAsFileRef();
            ObjectMetadata metadata = this.getObjectMetadata();
            metadata = metadata == null ? new ObjectMetadata() : metadata;
            metadata.setContentLength(record.get("/fileInfo/size").getValueAsLong());
            EventRecord eventRecord = this.createEventRecordForFileTransfer(record, bucket, fileName);
            InputStream is = (InputStream)FileRefUtil.getReadableStream(this.context, fileRef, InputStream.class, this.generatorService.wholeFileIncludeChecksumInTheEvents(), ChecksumAlgorithm.forApi(this.generatorService.wholeFileChecksumAlgorithm()), new FileRefStreamCloseEventHandler(eventRecord));
            Upload upload = this.doUpload(bucket, fileName, is, metadata);
            uploads.add(new UploadMetadata(upload, bucket, ImmutableList.of(record), ImmutableList.of(eventRecord)));
         } catch (OnRecordErrorException var13) {
            LOGGER.error("Error on record: ", var13);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, var13.getErrorCode(), var13.getParams()));
         }
      }

      return uploads;
   }
}
