package com.streamsets.pipeline.stage.destination.datalake.writer;

import com.google.common.collect.ImmutableMap;
import com.microsoft.azure.datalake.store.ADLFileOutputStream;
import com.microsoft.azure.datalake.store.ADLStoreClient;
import com.microsoft.azure.datalake.store.IfExists;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.io.fileref.FileRefStreamCloseEventHandler;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.stage.destination.datalake.Errors;
import java.io.IOException;
import java.util.Date;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class WholeFileFormatOutputStreamHandler implements OutputStreamHelper {
   private static final Logger LOG = LoggerFactory.getLogger(WholeFileFormatOutputStreamHandler.class);
   private Target.Context context;
   private ADLStoreClient client;
   private ADLFileOutputStream stream;
   private String uniquePrefix;
   private String fileNameEL;
   private WholeFileExistsAction wholeFileAlreadyExistsAction;
   private String tmpFileName;
   private String tmpFilePath;
   private ELEval fileNameEval;
   private ELVars fileNameVars;
   private EventRecord wholeFileEventRecord;

   public WholeFileFormatOutputStreamHandler(Target.Context context, ADLStoreClient client, String uniquePrefix, String fileNameEL, ELEval fileNameEval, ELVars fileNameVars, WholeFileExistsAction wholeFileAlreadyExistsAction) {
      this.context = context;
      this.client = client;
      this.uniquePrefix = uniquePrefix;
      this.fileNameEL = fileNameEL;
      this.fileNameEval = fileNameEval;
      this.fileNameVars = fileNameVars;
      this.wholeFileAlreadyExistsAction = wholeFileAlreadyExistsAction;
   }

   public ADLFileOutputStream getOutputStream(String tempFilePath) throws StageException, IOException {
      String filePath = this.tmpFilePath.replaceFirst("_tmp_", "");
      if (this.client.checkExists(filePath)) {
         if (this.wholeFileAlreadyExistsAction != WholeFileExistsAction.OVERWRITE) {
            throw new OnRecordErrorException(Errors.ADLS_05, new Object[]{filePath});
         }

         this.client.delete(filePath);
         LOG.debug(Utils.format(Errors.ADLS_05.getMessage(), new Object[]{filePath}) + "so deleting it");
      }

      this.stream = this.client.createFile(this.tmpFilePath, IfExists.OVERWRITE);
      return this.stream;
   }

   public void commitFile(String tmpFilePath) throws IOException {
      if (tmpFilePath != null) {
         boolean overwrite = this.wholeFileAlreadyExistsAction == WholeFileExistsAction.OVERWRITE;
         String dirPath = this.getDirPathForFile(tmpFilePath);
         String filePath = dirPath + "/" + this.tmpFileName.replaceFirst("_tmp_", "");
         this.client.rename(dirPath + "/" + this.tmpFileName, filePath, overwrite);
         this.context.toEvent(this.wholeFileEventRecord);
         tmpFilePath = null;
      }

   }

   public String getTempFilePath(String dirPath, Record record, Date recordTime) throws StageException {
      RecordEL.setRecordInContext(this.fileNameVars, record);
      TimeNowEL.setTimeNowInContext(this.fileNameVars, recordTime);
      String fileName = (String)this.fileNameEval.eval(this.fileNameVars, this.fileNameEL, String.class);
      this.tmpFileName = "_tmp_" + this.uniquePrefix + "-" + fileName;
      this.tmpFilePath = dirPath + "/" + this.tmpFileName;
      this.wholeFileEventRecord = this.createWholeFileEventRecord(record, this.tmpFilePath.replaceFirst("_tmp_", ""));
      return this.tmpFilePath;
   }

   public boolean shouldRoll(DataLakeDataGenerator dataGenerator) {
      return true;
   }

   public StreamCloseEventHandler getStreamCloseEventHandler() {
      return new FileRefStreamCloseEventHandler(this.wholeFileEventRecord);
   }

   private EventRecord createWholeFileEventRecord(Record record, String renamableFinalPath) throws StageException {
      try {
         FileRefUtil.validateWholeFileRecord(record);
      } catch (IllegalArgumentException var4) {
         throw new OnRecordErrorException(record, Errors.ADLS_00, new Object[]{var4});
      }

      return WholeFileProcessedEvent.FILE_TRANSFER_COMPLETE_EVENT.create(this.context).with("sourceFileInfo", record.get("/fileInfo").getValueAsMap()).withStringMap("targetFileInfo", ImmutableMap.of("path", renamableFinalPath)).create();
   }
}
