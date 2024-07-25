package com.streamsets.pipeline.stage.origin.s3;

import com.amazonaws.AbortedException;
import com.amazonaws.AmazonClientException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.api.service.dataformats.RecoverableDataParserException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.hashing.HashingUtil.HashType;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.util.FileNameUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AmazonS3Runnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(AmazonS3Runnable.class);
   private final PushSource.Context context;
   private final int runnerId;
   private final int batchSize;
   private final S3ConfigBean s3ConfigBean;
   private final S3Spooler spooler;
   private final AmazonS3Source amazonS3Source;
   private AmazonS3 s3Client;
   private DataParser parser;
   private S3Object object;
   private DataFormatParserService dataParser;
   private ErrorRecordHandler errorRecordHandler;
   private final Map gaugeMap;
   private S3ObjectSummary currentObject;

   public AmazonS3Runnable(PushSource.Context context, int batchSize, int threadNumber, S3ConfigBean s3ConfigBean, S3Spooler spooler, AmazonS3Source amazonS3Source) {
      this.context = context;
      this.runnerId = threadNumber;
      this.batchSize = batchSize;
      this.s3ConfigBean = s3ConfigBean;
      this.spooler = spooler;
      this.amazonS3Source = amazonS3Source;
      this.gaugeMap = (Map)context.createGauge("Amazon S3 Metrics for Thread - " + this.runnerId).getValue();
   }

   public void run() {
      String oldThreadName = Thread.currentThread().getName();
      Thread.currentThread().setName("Amazon S3 Runner - " + this.runnerId);

      try {
         this.s3Client = this.s3ConfigBean.s3Config.getS3Client();
         this.initGaugeIfNeeded();

         while(!this.context.isStopped()) {
            S3Offset offset = this.amazonS3Source.getOffset(this.runnerId);
            BatchContext batchContext = this.context.startBatch();
            this.errorRecordHandler = new DefaultErrorRecordHandler(this.context, batchContext);
            this.dataParser = (DataFormatParserService)this.context.getService(DataFormatParserService.class);
            this.dataParser.setStringBuilderPoolSize(this.s3ConfigBean.numberOfThreads);

            try {
               this.amazonS3Source.updateOffset(this.runnerId, this.produce(offset, this.batchSize, batchContext));
            } catch (BadSpoolObjectException var11) {
               LOG.error(ErrorLogFormatter.formatException(Errors.S3_SPOOLDIR_01, var11, new Object[]{var11.getObject(), var11.getPos(), var11.toString()}));
               this.context.reportError(Errors.S3_SPOOLDIR_01, new Object[]{var11.getObject(), var11.getPos(), var11.toString()});

               try {
                  this.spooler.handleCurrentObjectAsError();
               } catch (AmazonClientException var10) {
                  throw new StageException(Errors.S3_SPOOLDIR_24, new Object[]{var10});
               }

               this.amazonS3Source.updateOffset(this.runnerId, new S3Offset(offset, "-1"));
            }
         }
      } finally {
         Thread.currentThread().setName(oldThreadName);
         IOUtils.closeQuietly(this.parser);
      }

   }

   private S3Offset produce(S3Offset offset, int maxBatchSize, BatchContext batchContext) throws StageException, BadSpoolObjectException {
      BatchMaker batchMaker = batchContext.getBatchMaker();
      if (offset != null) {
         this.spooler.postProcessOlderObjectIfNeeded(offset);
      }

      if (this.needToFetchNextObjectFromSpooler(offset)) {
         this.updateGauge(AmazonS3Runnable.Status.SPOOLING, null);
         offset = this.fetchNextObjectFromSpooler(offset, batchContext);
         LOG.debug("Object '{}' with offset '{}' fetched from Spooler", offset.getKey(), offset.getOffset());
         if (this.getCurrentObject() != null) {
            this.amazonS3Source.sendNewFileEvent(offset.getKey(), batchContext);
         }
      } else {
         LOG.debug("Checking if Object '{}' has been modified between batches", this.getCurrentObject().getKey());
         if (!this.getCurrentObject().getETag().equals(offset.geteTag())) {
            LOG.debug("Object '{}' has been modified between batches. Sending the object to error", this.getCurrentObject().getKey());

            try {
               this.spooler.handleCurrentObjectAsError();
            } catch (AmazonClientException var27) {
               throw new StageException(Errors.S3_SPOOLDIR_24, new Object[]{var27.toString(), var27});
            }

            offset = this.fetchNextObjectFromSpooler(offset, batchContext);
         }
      }

      S3ObjectSummary s3Object = this.getCurrentObject();
      if (s3Object != null) {
         this.amazonS3Source.updateOffset(this.runnerId, offset);

         try {
            if (this.parser == null) {
               String recordId = this.s3ConfigBean.s3Config.bucket + this.s3ConfigBean.s3Config.delimiter + s3Object.getKey();
               if (this.dataParser.isWholeFileFormat()) {
                  this.handleWholeFileDataFormat(s3Object, recordId);
               } else {
                  if (this.context.isPreview()) {
                     long fetchSize = Math.min(s3Object.getSize(), 1048576L);
                     if (fetchSize > 0L) {
                        this.object = AmazonS3Util.getObjectRange(this.s3Client, this.s3ConfigBean.s3Config.bucket, s3Object.getKey(), fetchSize, this.s3ConfigBean.sseConfig.useCustomerSSEKey, this.s3ConfigBean.sseConfig.customerKey, this.s3ConfigBean.sseConfig.customerKeyMd5, this.context);
                     } else {
                        LOG.warn("Size of object with key '{}' is 0", s3Object.getKey());
                        this.object = AmazonS3Util.getObject(this.s3Client, this.s3ConfigBean.s3Config.bucket, s3Object.getKey(), this.s3ConfigBean.sseConfig.useCustomerSSEKey, this.s3ConfigBean.sseConfig.customerKey, this.s3ConfigBean.sseConfig.customerKeyMd5, this.context);
                     }
                  } else {
                     this.object = AmazonS3Util.getObject(this.s3Client, this.s3ConfigBean.s3Config.bucket, s3Object.getKey(), this.s3ConfigBean.sseConfig.useCustomerSSEKey, this.s3ConfigBean.sseConfig.customerKey, this.s3ConfigBean.sseConfig.customerKeyMd5, this.context);
                  }

                  this.parser = this.dataParser.getParser(recordId, new DelegateS3ObjectInputStream(this.object), offset.getOffset());
               }

               this.sendLineageEvent(s3Object);
            }

            int i = 0;
            this.updateGauge(AmazonS3Runnable.Status.READING, offset.toString());

            while(i < maxBatchSize && Objects.nonNull(this.parser)) {
               try {
                  Record record;
                  try {
                     record = this.parser.parse();
                  } catch (RecoverableDataParserException var28) {
                     record = var28.getUnparsedRecord();
                     this.setHeaders(record, this.object);
                     this.errorRecordHandler.onError(new OnRecordErrorException(record, var28.getErrorCode(), var28.getParams()));
                     continue;
                  }

                  if (record == null) {
                     offset = this.closeParserAndSendFinishEvent(offset, batchContext);
                     break;
                  }

                  this.setHeaders(record, this.object);
                  batchMaker.addRecord(record, new String[0]);
                  this.amazonS3Source.incrementNoMoreDataRecordCount();
                  this.amazonS3Source.incrementFileFinishedRecordCounter(offset.getKey());
                  ++i;
                  String parserOffset = this.parser.getOffset();
                  offset = new S3Offset(offset, parserOffset);
                  if (parserOffset.equalsIgnoreCase("-1")) {
                     offset = this.closeParserAndSendFinishEvent(offset, batchContext);
                  }
               } catch (ObjectLengthException var29) {
                  this.errorRecordHandler.onError(Errors.S3_SPOOLDIR_02, new Object[]{s3Object.getKey(), offset.toString(), var29});
                  this.amazonS3Source.incrementNoMoreDataErrorCount();
                  this.amazonS3Source.incrementFileFinishedErrorCounter(offset.getKey());
                  offset = new S3Offset(offset, "-1");
               }
            }
         } catch (AmazonClientException var30) {
            LOG.error("Error processing object with key '{}' offset '{}'", new Object[]{s3Object.getKey(), offset, var30});
            throw new StageException(Errors.S3_SPOOLDIR_25, new Object[]{var30.toString(), var30});
         } catch (DataParserException | IOException var31) {
            if (var31.getCause() instanceof SocketException) {
               this.amazonS3Source.updateOffset(this.runnerId, offset);
               LOG.error("Captured exception of type '{}', committing current offset", var31.getCause().toString());
            } else if (!(var31.getCause() instanceof AbortedException)) {
               offset = new S3Offset(offset, "-1");
               String exOffset;
               if (var31 instanceof OverrunException) {
                  exOffset = String.valueOf(((OverrunException)var31).getStreamOffset());
               } else {
                  try {
                     exOffset = this.parser != null ? this.parser.getOffset() : "-1";
                  } catch (IOException var26) {
                     LOG.warn("Could not get the object offset to report with error, reason: {}", var26.toString(), var31);
                     exOffset = "-1";
                  }
               }

               switch (this.context.getOnErrorRecord()) {
                  case DISCARD:
                     break;
                  case TO_ERROR:
                     throw new BadSpoolObjectException(s3Object.getKey(), exOffset, var31);
                  case STOP_PIPELINE:
                     this.context.reportError(Errors.S3_SPOOLDIR_03, new Object[]{s3Object.getKey(), exOffset, var31.toString(), var31});
                     throw new StageException(Errors.S3_SPOOLDIR_03, new Object[]{s3Object.getKey(), exOffset, var31.toString(), var31});
                  default:
                     throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{this.context.getOnErrorRecord(), var31}));
               }
            }
         } finally {
            if ("-1".equals(offset.getOffset())) {
               if (this.parser != null) {
                  try {
                     this.parser.close();
                     this.parser = null;
                  } catch (IOException var25) {
                     LOG.debug("Exception while closing parser : '{}'", var25, var25);
                  }
               }

               if (this.object != null) {
                  try {
                     this.object.close();
                     this.object = null;
                  } catch (IOException var24) {
                     LOG.debug("Exception while closing S3 object : '{}'", var24, var24);
                  }
               }
            }

         }
      }

      if (!this.context.processBatch(batchContext) && this.context.getDeliveryGuarantee().equals(DeliveryGuarantee.AT_LEAST_ONCE)) {
         return null;
      } else {
         this.updateGauge(AmazonS3Runnable.Status.BATCH_GENERATED, offset.toString());
         return offset;
      }
   }

   private S3Offset closeParserAndSendFinishEvent(S3Offset offset, BatchContext batchContext) throws IOException {
      this.parser.close();
      this.parser = null;
      if (this.object != null) {
         this.object.close();
         this.object = null;
      }

      this.amazonS3Source.incrementNoMoreDataFileCount();
      this.amazonS3Source.sendFileFinishedEvent(offset.getKey(), batchContext);
      return new S3Offset(offset, "-1");
   }

   private void handleWholeFileDataFormat(S3ObjectSummary s3ObjectSummary, String recordId) throws StageException {
      S3Object partialS3ObjectForMetadata;
      if (s3ObjectSummary.getSize() == 0L) {
         partialS3ObjectForMetadata = AmazonS3Util.getObject(this.s3Client, this.s3ConfigBean.s3Config.bucket, s3ObjectSummary.getKey(), this.s3ConfigBean.sseConfig.useCustomerSSEKey, this.s3ConfigBean.sseConfig.customerKey, this.s3ConfigBean.sseConfig.customerKeyMd5, this.context);
      } else {
         partialS3ObjectForMetadata = AmazonS3Util.getObjectRange(this.s3Client, this.s3ConfigBean.s3Config.bucket, s3ObjectSummary.getKey(), 1L, this.s3ConfigBean.sseConfig.useCustomerSSEKey, this.s3ConfigBean.sseConfig.customerKey, this.s3ConfigBean.sseConfig.customerKeyMd5, this.context);
      }

      S3FileRef.Builder s3FileRefBuilder = (S3FileRef.Builder)((S3FileRef.Builder)((S3FileRef.Builder)((S3FileRef.Builder)(new S3FileRef.Builder()).s3Client(this.s3Client).s3ObjectSummary(s3ObjectSummary).useSSE(this.s3ConfigBean.sseConfig.useCustomerSSEKey).customerKey(this.s3ConfigBean.sseConfig.customerKey).customerKeyMd5(this.s3ConfigBean.sseConfig.customerKeyMd5).context(this.context).bufferSize((int)this.dataParser.suggestedWholeFileBufferSize())).createMetrics(true)).totalSizeInBytes(s3ObjectSummary.getSize())).rateLimit(this.dataParser.wholeFileRateLimit());
      if (this.dataParser.isWholeFileChecksumRequired()) {
         ((S3FileRef.Builder)((S3FileRef.Builder)s3FileRefBuilder.verifyChecksum(true)).checksumAlgorithm(HashType.MD5)).checksum(partialS3ObjectForMetadata.getObjectMetadata().getETag());
      }

      Map metadata = AmazonS3Util.getMetaData(partialS3ObjectForMetadata);
      metadata.put("bucket", s3ObjectSummary.getBucketName());
      metadata.put("objectKey", s3ObjectSummary.getKey());
      metadata.put("owner", s3ObjectSummary.getOwner());
      metadata.put("size", s3ObjectSummary.getSize());
      metadata.put("filename", s3ObjectSummary.getKey());
      metadata.remove("Content-Length");
      this.parser = this.dataParser.getParser(recordId, metadata, s3FileRefBuilder.build());
      this.object = partialS3ObjectForMetadata;
   }

   private boolean needToFetchNextObjectFromSpooler(S3Offset s3Offset) {
      return this.getCurrentObject() == null || s3Offset.getKey() == null || s3Offset.getKey().equals("") || "-1".equals(s3Offset.getOffset());
   }

   private S3ObjectSummary getCurrentObject() {
      return this.currentObject;
   }

   private void setCurrentObject(S3ObjectSummary currentObject) {
      this.currentObject = currentObject;
   }

   private S3Offset fetchNextObjectFromSpooler(S3Offset s3Offset, BatchContext batchContext) throws StageException {
      this.setCurrentObject((S3ObjectSummary)null);

      try {
         S3ObjectSummary nextAvailObj = null;

         do {
            if (nextAvailObj != null) {
               LOG.warn("Ignoring object '{}' in spool directory as is lesser than offset object '{}'", nextAvailObj.getKey(), s3Offset.getKey());
            }

            nextAvailObj = this.spooler.poolForObject(this.amazonS3Source, (long)this.s3ConfigBean.basicConfig.maxWaitTime, TimeUnit.MILLISECONDS, batchContext);
         } while(!this.isEligible(nextAvailObj, s3Offset));

         if (nextAvailObj == null) {
            LOG.debug("No new object available in spool queue after '{}' secs, producing empty batch", this.s3ConfigBean.basicConfig.maxWaitTime / 1000);
         } else {
            this.setCurrentObject(nextAvailObj);
            if (s3Offset.getKey() == null || s3Offset.getKey().equals("") || this.isLaterThan(nextAvailObj.getKey(), nextAvailObj.getLastModified().getTime(), s3Offset.getKey(), Long.parseLong(s3Offset.getTimestamp()))) {
               s3Offset = new S3Offset(this.getCurrentObject().getKey(), "0", this.getCurrentObject().getETag(), String.valueOf(this.getCurrentObject().getLastModified().getTime()));
            }
         }
      } catch (InterruptedException var4) {
         LOG.warn("Pooling interrupted");
      } catch (AmazonClientException var5) {
         throw new StageException(Errors.S3_SPOOLDIR_23, new Object[]{var5.toString(), var5});
      }

      return s3Offset;
   }

   private boolean isLaterThan(String nextKey, long nextTimeStamp, String originalKey, long originalTimestamp) {
      ObjectOrdering objectOrdering = this.s3ConfigBean.s3FileConfig.objectOrdering;
      switch (objectOrdering) {
         case TIMESTAMP:
            return nextTimeStamp > originalTimestamp || nextTimeStamp == originalTimestamp && nextKey.compareTo(originalKey) > 0;
         case LEXICOGRAPHICAL:
            return nextKey.compareTo(originalKey) > 0;
         default:
            throw new IllegalArgumentException("Unknown ordering: " + objectOrdering.getLabel());
      }
   }

   private boolean isEligible(S3ObjectSummary nextAvailObj, S3Offset s3Offset) {
      ObjectOrdering objectOrdering = this.s3ConfigBean.s3FileConfig.objectOrdering;
      switch (objectOrdering) {
         case TIMESTAMP:
            return nextAvailObj == null || s3Offset == null || nextAvailObj.getLastModified().getTime() >= Long.parseLong(s3Offset.getTimestamp());
         case LEXICOGRAPHICAL:
            return nextAvailObj == null || s3Offset == null || s3Offset.getKey() == null || s3Offset.getKey().equals("") || nextAvailObj.getKey().compareTo(s3Offset.getKey()) > 0 || nextAvailObj.getKey().compareTo(s3Offset.getKey()) == 0 && AmazonS3Util.parseOffset(s3Offset) != -1L;
         default:
            throw new IllegalArgumentException("Unknown ordering: " + objectOrdering.getLabel());
      }
   }

   private void sendLineageEvent(S3ObjectSummary s3Object) {
      LineageEvent event = this.context.createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.S3.name());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, s3Object.getKey());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.s3ConfigBean.s3Config.bucket);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), FileNameUtil.getExtension(s3Object.getKey()));
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), FileNameUtil.getBaseName(s3Object.getKey()));
      event.setProperties(props);
      this.context.publishLineageEvent(event);
   }

   private void setHeaders(Record record, S3Object object) {
      if (this.s3ConfigBean.enableMetaData) {
         Map metaData = AmazonS3Util.getMetaData(object);
         Iterator var4 = metaData.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            boolean shouldAddThisMetadata = !this.dataParser.isWholeFileFormat() || !((String)entry.getKey()).equals("Content-Length");
            if (shouldAddThisMetadata) {
               String value = entry.getValue() == null ? "" : entry.getValue().toString();
               record.getHeader().setAttribute((String)entry.getKey(), value);
            }
         }

         record.getHeader().setAttribute("Name", object.getKey());
      }

   }

   private void initGaugeIfNeeded() {
      this.gaugeMap.put("Thread Name", Thread.currentThread().getName());
      this.gaugeMap.put("Status", "");
      this.gaugeMap.put("bucket", "");
      this.gaugeMap.put("objectKey", "");
   }

   private void updateGauge(Status status, String offset) {
      this.gaugeMap.put("Status", status.name());
      this.gaugeMap.put("objectKey", this.currentObject == null ? "" : this.currentObject.getKey());
      this.gaugeMap.put("bucket", this.currentObject == null ? "" : this.currentObject.getBucketName());
      this.gaugeMap.put("Current Offset", offset == null ? "" : offset);
   }

   private static enum Status {
      SPOOLING,
      READING,
      BATCH_GENERATED;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{SPOOLING, READING, BATCH_GENERATED};
      }
   }

   private static class DelegateS3ObjectInputStream extends InputStream {
      private final S3Object s3Object;

      public DelegateS3ObjectInputStream(S3Object s3Object) {
         this.s3Object = s3Object;
      }

      public int available() {
         return (int)this.s3Object.getObjectMetadata().getInstanceLength();
      }

      public int read(byte[] b, int off, int len) throws IOException {
         return this.s3Object.getObjectContent().read(b, off, len);
      }

      public int read() throws IOException {
         return this.s3Object.getObjectContent().read();
      }
   }
}
