package com.streamsets.pipeline.lib.dirspooler.client.runnable;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.api.service.dataformats.RecoverableDataParserException;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.PostProcessingHandler;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClient;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientObject;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientSourceConfigBean;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerFileRef;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.offset.SpoolerOffset;
import com.streamsets.pipeline.lib.dirspooler.client.utils.SpoolerUtils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.hashing.HashingUtil.HashType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ReaderRunnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(ReaderRunnable.class);
   private final PushSource.Context context;
   private final int runnerId;
   private final int batchSize;
   private SpoolerClientObject currentObject;
   private SpoolerOffset offset;
   private final ClientAccessor accessor;
   private final SpoolerClient spoolerClient;
   private final SpoolerClientSourceConfigBean configBean;
   private ErrorRecordHandler errorRecordHandler;
   private final PostProcessingHandler postProcessingHandler;
   private DataParser parser;
   private DataFormatParserService dataParser;
   private final Map gaugeMap;

   public ReaderRunnable(PushSource.Context context, int threadNumber, int batchSize, ClientAccessor accessor, SpoolerClient spoolerClient, PostProcessingHandler postProcessingHandler, SpoolerClientSourceConfigBean configBean) {
      this.context = context;
      this.runnerId = threadNumber;
      this.batchSize = batchSize;
      this.accessor = accessor;
      this.spoolerClient = spoolerClient;
      this.postProcessingHandler = postProcessingHandler;
      this.configBean = configBean;
      this.gaugeMap = (Map)context.createGauge("Client Producer Metrics for Thread - " + this.runnerId).getValue();
   }

   public void run() {
      String oldThreadName = Thread.currentThread().getName();
      Thread.currentThread().setName("Reader Client Runner - " + this.runnerId);

      try {
         this.dataParser = (DataFormatParserService)this.context.getService(DataFormatParserService.class);

         while(!this.context.isStopped()) {
            BatchContext batchContext = this.context.startBatch();
            this.offset = this.spoolerClient.getOffset(this.runnerId);
            this.errorRecordHandler = new DefaultErrorRecordHandler(this.context, batchContext);
            this.produce(this.batchSize, batchContext);
         }
      } finally {
         Thread.currentThread().setName(oldThreadName);
         IOUtils.closeQuietly(this.parser);
      }

   }

   private void produce(int maxBatchSize, BatchContext batchContext) {
      SpoolerUtils.updateProducerGauge(this.gaugeMap, SpoolerUtils.Status.ON_HOLD, null, null);
      BatchMaker batchMaker = batchContext.getBatchMaker();
      SpoolerOffset previousOffset = new SpoolerOffset();
      previousOffset.fromOffset(this.offset);
      this.setObjectForProcessing(batchContext);
      if (this.offset.isValid() && !this.offset.isProcessed()) {
         InputStream objectContent = null;
         if (this.currentObject != null) {
            this.spoolerClient.updateOffset(this.runnerId, this.offset);

            try {
               if (this.parser == null) {
                  objectContent = this.createDataParser();
               }

               SpoolerUtils.updateProducerGauge(this.gaugeMap, SpoolerUtils.Status.READING, this.offset, this.currentObject);

               int parsed;
               for(int parsedRecords = 0; parsedRecords < maxBatchSize; parsedRecords += parsed) {
                  parsed = this.parseRecord(batchMaker, batchContext, objectContent);
                  if (parsed < 1) {
                     break;
                  }
               }
            } catch (Exception var11) {
               this.handleBatchException(var11);
            } finally {
               if (this.offset.isProcessed()) {
                  this.finalizeObject(objectContent);
               }

               this.spoolerClient.updateOffset(this.runnerId, this.offset);
            }
         }
      }

      if (!this.context.processBatch(batchContext) && this.context.getDeliveryGuarantee().equals(DeliveryGuarantee.AT_LEAST_ONCE)) {
         this.spoolerClient.updateOffset(this.runnerId, previousOffset);
      }

      SpoolerUtils.updateProducerGauge(this.gaugeMap, SpoolerUtils.Status.BATCH_GENERATED, this.offset, this.currentObject);
   }

   private int parseRecord(BatchMaker batchMaker, BatchContext batchContext, InputStream content) throws IOException {
      int parsed = 0;

      try {
         Record record = this.parser.parse();
         if (record != null) {
            this.setHeaders(record, this.currentObject);
            batchMaker.addRecord(record, new String[0]);
            this.spoolerClient.incrementNoMoreDataRecordCount();
            this.spoolerClient.incrementObjectProcessedRecordCounter(this.offset.getKey());
            this.offset.setParserOffset(this.parser.getOffset());
            parsed = 1;
         } else {
            this.parser.close();
            this.parser = null;
            if (content != null) {
               content.close();
            }

            this.spoolerClient.incrementNoMoreDataObjectCount();
            this.spoolerClient.sendObjectFinishedEvent(this.offset.getKey(), batchContext);
            this.offset.setProcessed(true);
            LOG.debug("Object with key '{}' and eTag '{}' finished processing", this.offset.getKey(), this.offset.getETag());
         }
      } catch (ObjectLengthException var6) {
         this.handleObjectLengthException(var6);
      } catch (RecoverableDataParserException var7) {
         this.handleRecoverableDataParserException(var7);
      }

      return parsed;
   }

   private void setObjectForProcessing(BatchContext batchContext) {
      if (this.currentObject == null && this.offset.isValid() && !this.offset.isProcessed()) {
         String currentObjectKey = this.offset.getKey();
         if (this.isObjectValid(currentObjectKey)) {
            this.currentObject = new SpoolerClientObject(currentObjectKey, this.accessor.getClientLocation(), this.accessor.getSize(currentObjectKey), this.accessor.getLastModified(currentObjectKey), this.accessor.getETag(currentObjectKey), false);
            this.currentObject.addMetadata(this.accessor.generateMetadata(currentObjectKey));
            this.currentObject.addCustomMetadata(this.offset.getMetadata());
            this.currentObject.addCustomMetadata(this.accessor.generateCustomMetadata(currentObjectKey));
         } else {
            this.fetchNextObjectFromSpooler(batchContext);
         }
      } else if (this.currentObject != null && !this.offset.isProcessed()) {
         if (!this.isObjectValid(this.currentObject.getKey())) {
            this.fetchNextObjectFromSpooler(batchContext);
         }
      } else {
         this.fetchNextObjectFromSpooler(batchContext);
      }

   }

   private boolean isObjectValid(String objectKey) {
      LOG.debug("Checking previous Object with key '{}'", objectKey);
      if (!this.accessor.objectExists(objectKey)) {
         LOG.error("Object with key '{}' offset does not exist anymore. Ignoring", objectKey);
         return false;
      } else {
         String currentETag = this.accessor.getETag(objectKey);
         if (!currentETag.equals(this.offset.getETag())) {
            LOG.error("Object with key '{}' retrieved has been modified between batches. Previous eTag was: '{}'. Current eTag is: '{}' Ignoring", new Object[]{objectKey, this.offset.getETag(), currentETag});
            return false;
         } else {
            LOG.debug("Object '{}' exists and eTag '{}' matches with remote object, continuing processing", objectKey, this.offset.getETag());
            return true;
         }
      }
   }

   private void fetchNextObjectFromSpooler(BatchContext batchContext) throws StageException {
      this.currentObject = null;
      SpoolerUtils.updateProducerGauge(this.gaugeMap, SpoolerUtils.Status.WAITING_FOR_OBJECT, this.offset, this.currentObject);
      SpoolerClientObject nextAvailObj = this.spoolerClient.poolForObject((long)this.configBean.basicConfig.maxWaitTime, TimeUnit.MILLISECONDS, batchContext);
      if (nextAvailObj == null) {
         LOG.debug("No new object available in queue after '{}' secs, producing empty batch", this.configBean.basicConfig.maxWaitTime / 1000);
      } else {
         LOG.debug("Object '{}' with eTag '{}' retrieved from the queue", nextAvailObj.getKey(), nextAvailObj.getETag());
         this.spoolerClient.sendNewObjectEvent(nextAvailObj.getKey(), batchContext);
         this.currentObject = nextAvailObj;
         SpoolerOffset newOffset = new SpoolerOffset();
         newOffset.fromObject(this.currentObject, this.spoolerClient.getObjectOrdering());
         if (this.offset.isBefore(newOffset)) {
            this.offset = newOffset;
            this.spoolerClient.updateOffset(this.runnerId, this.offset);
         }
      }

   }

   private void finalizeObject(InputStream objectContent) {
      if (this.parser != null) {
         try {
            this.parser.close();
            this.parser = null;
         } catch (IOException var4) {
            LOG.debug("Exception while closing parser : '{}'", var4, var4);
         }
      }

      if (objectContent != null) {
         try {
            objectContent.close();
         } catch (IOException var3) {
            LOG.debug("Exception while closing object : '{}'", var3, var3);
         }
      }

      if (this.postProcessingHandler.handlePostProcessing(this.offset)) {
         this.currentObject = null;
      }

   }

   private InputStream createDataParser() throws DataParserException {
      InputStream objectContent = null;
      String recordId = this.accessor.getClientLocation() + this.accessor.getDelimiter() + this.currentObject.getKey();
      if (this.dataParser.isWholeFileFormat()) {
         this.parser = this.handleWholeFileDataFormat(this.currentObject, recordId);
      } else {
         if (this.context.isPreview()) {
            long fetchSize = Math.min(this.currentObject.getSize(), 1048576L);
            if (fetchSize > 0L) {
               objectContent = this.accessor.getObjectContent(this.currentObject.getKey(), fetchSize);
            } else {
               LOG.warn("Size of object with key '{}' is 0", this.currentObject.getKey());
               objectContent = this.accessor.getObjectContent(this.currentObject.getKey());
            }
         } else {
            objectContent = this.accessor.getObjectContent(this.currentObject.getKey());
         }

         this.parser = this.dataParser.getParser(recordId, objectContent, this.offset.getParserOffset());
      }

      this.spoolerClient.sendLineageEvent(this.currentObject);
      return objectContent;
   }

   private DataParser handleWholeFileDataFormat(SpoolerClientObject object, String recordId) throws StageException {
      object.addMetadata(this.accessor.generateMetadata(object.getKey()));
      object.addCustomMetadata(this.accessor.generateCustomMetadata(object.getKey()));
      SpoolerFileRef.Builder fileRefBuilder = (SpoolerFileRef.Builder)((SpoolerFileRef.Builder)((SpoolerFileRef.Builder)((SpoolerFileRef.Builder)SpoolerFileRef.builder().accessor(this.accessor).spoolerObject(object).bufferSize((int)this.dataParser.suggestedWholeFileBufferSize())).createMetrics(true)).totalSizeInBytes(object.getSize())).rateLimit(this.dataParser.wholeFileRateLimit());
      if (this.dataParser.isWholeFileChecksumRequired()) {
         ((SpoolerFileRef.Builder)((SpoolerFileRef.Builder)fileRefBuilder.verifyChecksum(true)).checksumAlgorithm(HashType.MD5)).checksum(object.getETag());
      }

      return this.dataParser.getParser(recordId, object.getCustomMetadata(), fileRefBuilder.build());
   }

   private void setHeaders(Record record, SpoolerClientObject spoolerObject) {
      if (this.configBean.enableMetaData) {
         spoolerObject.addMetadata(this.accessor.generateMetadata(spoolerObject.getKey()));
         spoolerObject.addCustomMetadata(this.accessor.generateCustomMetadata(spoolerObject.getKey()));
         Map metadata = spoolerObject.getCompleteMetadata();
         Iterator var4 = metadata.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            boolean shouldAddThisMetadata = !this.dataParser.isWholeFileFormat() || !((String)entry.getKey()).equals("Content-Length");
            if (shouldAddThisMetadata) {
               String value = entry.getValue() == null ? "" : entry.getValue().toString();
               record.getHeader().setAttribute((String)entry.getKey(), value);
            }
         }
      }

   }

   public void handleObjectLengthException(Exception ex) {
      LOG.error(ErrorLogFormatter.formatException(Errors.SPOOLDIR_02, ex, new Object[]{this.currentObject.getKey(), this.offset.getParserOffset()}));
      this.errorRecordHandler.onError(Errors.SPOOLDIR_02, new Object[]{this.currentObject.getKey(), this.offset.getParserOffset(), ex});
      this.spoolerClient.incrementNoMoreDataErrorCount();
      this.spoolerClient.incrementObjectProcessedErrorCounter(this.offset.getKey());
      this.offset.setProcessed(true);
   }

   public void handleRecoverableDataParserException(RecoverableDataParserException ex) {
      Record errorRecord = ex.getUnparsedRecord();
      this.setHeaders(errorRecord, this.currentObject);
      this.errorRecordHandler.onError(new OnRecordErrorException(errorRecord, ex.getErrorCode(), ex.getParams()));
   }

   public void handleBatchException(Exception ex) {
      if (ex instanceof OverrunException) {
         this.offset.setParserOffset(String.valueOf(((OverrunException)ex).getStreamOffset()));
      } else {
         try {
            if (this.parser == null) {
               this.offset.setProcessed(true);
            } else {
               this.offset.setParserOffset(this.parser.getOffset());
            }
         } catch (IOException var3) {
            LOG.warn("Could not get the object error parser offset position, reason: {}", var3, ex);
            this.offset.setProcessed(true);
         }
      }

      String errorInformation = ErrorInformationRetriever.retrieveErrorCause(ex);
      LOG.error(ErrorLogFormatter.formatException(Errors.SPOOLDIR_04, ex, new Object[]{this.currentObject.getKey(), this.offset.getParserOffset(), errorInformation}));
      this.errorRecordHandler.onError(Errors.SPOOLDIR_04, new Object[]{this.currentObject.getKey(), this.offset.getParserOffset(), errorInformation, ex});
      if (this.postProcessingHandler.handleErrorProcessing(this.offset)) {
         this.currentObject = null;
      }

   }
}
