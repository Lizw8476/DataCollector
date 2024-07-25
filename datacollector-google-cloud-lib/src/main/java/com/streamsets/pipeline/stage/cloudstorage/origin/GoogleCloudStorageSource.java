package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.paging.Page;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import com.google.cloud.storage.StorageOptions;
import com.google.cloud.storage.Storage.BlobListOption;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.MinMaxPriorityQueue;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.hashing.HashingUtil.HashType;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import com.streamsets.pipeline.lib.util.AntPathMatcher;
import com.streamsets.pipeline.stage.cloudstorage.lib.Errors;
import com.streamsets.pipeline.stage.cloudstorage.lib.GcsUtil;
import com.streamsets.pipeline.stage.cloudstorage.lib.resilience.GCSRetryPolicy;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.codec.binary.Hex;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GoogleCloudStorageSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(GoogleCloudStorageSource.class);
   private static final String OFFSET_DELIMITER = "::";
   private static final String START_FILE_OFFSET = "0";
   private static final String END_FILE_OFFSET = "-1";
   private static final String OFFSET_FORMAT = "%d::%s::%s";
   private static final String BUCKET = "bucket";
   private static final String FILE = "file";
   private static final String SIZE = "size";
   private Storage storage;
   private GCSOriginConfig gcsOriginConfig;
   private DataParser parser;
   private AntPathMatcher antPathMatcher;
   private MinMaxPriorityQueue minMaxPriorityQueue;
   private CredentialsProvider credentialsProvider;
   private ELEval rateLimitElEval;
   private ELVars rateLimitElVars;
   private long noMoreDataRecordCount;
   private long noMoreDataErrorCount;
   private long noMoreDataFileCount;
   private Blob blob = null;
   private GCSObjectPostProcessingHandler postProcessingBlobHandler;
   private GCSObjectPostProcessingHandler postProcessingErrorBlobHandler;
   private boolean checkBatchSize = true;
   private GCSRetryPolicy retryPolicy;
   private final String eventName = "GCS-Read";

   GoogleCloudStorageSource(GCSOriginConfig gcsOriginConfig) {
      this.gcsOriginConfig = gcsOriginConfig;
      this.retryPolicy = new GCSRetryPolicy("GCS-Read", gcsOriginConfig.numberOfRetries, gcsOriginConfig.retryInterval);
   }

   protected List init() {
      List issues = this.gcsOriginConfig.init(this.getContext(), super.init());
      this.minMaxPriorityQueue = MinMaxPriorityQueue.orderedBy((Blob o1, Blob o2) -> {
         int result = o1.getUpdateTime().compareTo(o2.getUpdateTime());
         return result != 0 ? result : o1.getGeneratedId().compareTo(o2.getGeneratedId());
      }).maximumSize(this.gcsOriginConfig.maxResultQueueSize).create();
      this.antPathMatcher = new AntPathMatcher();
      this.gcsOriginConfig.credentials.getCredentialsProvider(this.getContext(), issues).ifPresent((p) -> {
         this.credentialsProvider = p;
      });
      if (issues.isEmpty()) {
         try {
            if (this.credentialsProvider != null && this.credentialsProvider.getCredentials() != null) {
               this.storage = (Storage)((StorageOptions.Builder)StorageOptions.newBuilder().setCredentials(this.credentialsProvider.getCredentials())).build().getService();
            } else {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "gcsOriginConfig.credentials.connection.credentialsProvider", Errors.GCS_13, new Object[0]));
            }
         } catch (IOException var3) {
            LOG.error("Error when initializing storage. Reason : {}", var3.toString());
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "gcsOriginConfig.credentials.connection.credentialsProvider", Errors.GCS_01, new Object[]{var3}));
         }
      }

      if (this.gcsOriginConfig.dataFormat.equals(DataFormat.WHOLE_FILE) && (this.gcsOriginConfig.gcsPostProcessingConfig.postProcessingOption.equals(PostProcessingOptions.DELETE) || this.gcsOriginConfig.gcsPostProcessingConfig.postProcessingOption.equals(PostProcessingOptions.ARCHIVE) && (this.gcsOriginConfig.gcsPostProcessingConfig.archivingOption.equals(GCSArchivingOption.MOVE_TO_BUCKET) || this.gcsOriginConfig.gcsPostProcessingConfig.archivingOption.equals(GCSArchivingOption.MOVE_TO_PREFIX)))) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.GCS.name(), "gcsOriginConfig.gcsPostProcessingConfig.postProcessingOption", Errors.GCS_11, new Object[0]));
      }

      this.rateLimitElEval = FileRefUtil.createElEvalForRateLimit(this.getContext());
      this.rateLimitElVars = ((Source.Context)this.getContext()).createELVars();
      this.postProcessingBlobHandler = new GCSObjectPostProcessingHandler(this.storage, this.gcsOriginConfig.gcsPostProcessingConfig);
      this.postProcessingErrorBlobHandler = new GCSObjectPostProcessingHandler(this.storage, this.gcsOriginConfig.gcsOriginErrorConfig);
      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      maxBatchSize = Math.min(maxBatchSize, this.gcsOriginConfig.basicConfig.maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.gcsOriginConfig.basicConfig.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.GCS_07, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      long minTimestamp = 0L;
      String blobGeneratedId = "";
      String fileOffset = "0";
      if (!Strings.isNullOrEmpty(lastSourceOffset)) {
         minTimestamp = this.getMinTimestampFromOffset(lastSourceOffset);
         fileOffset = this.getFileOffsetFromOffset(lastSourceOffset);
         blobGeneratedId = this.getBlobIdFromOffset(lastSourceOffset);
      }

      if (this.parser == null) {
         if (this.minMaxPriorityQueue.isEmpty()) {
            try {
               this.poolForFiles(minTimestamp, blobGeneratedId, fileOffset);
            } catch (Exception var16) {
               throw new StageException(Errors.GCS_12, new Object[]{"GCS-Read", var16.toString(), var16});
            }
         }

         do {
            this.blob = (Blob)this.minMaxPriorityQueue.pollFirst();
            if (this.blob == null) {
               LOG.info("sending no-more-data event.  records {} errors {} files {} ", new Object[]{this.noMoreDataRecordCount, this.noMoreDataErrorCount, this.noMoreDataFileCount});
               NoMoreDataEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("record-count", this.noMoreDataRecordCount).with("error-count", this.noMoreDataErrorCount).with("file-count", this.noMoreDataFileCount).createAndSend();
               this.noMoreDataRecordCount = 0L;
               this.noMoreDataErrorCount = 0L;
               this.noMoreDataFileCount = 0L;

               try {
                  LOG.debug("No new files available, waiting {} ms.", this.gcsOriginConfig.basicConfig.maxWaitTime);
                  Thread.sleep((long)this.gcsOriginConfig.basicConfig.maxWaitTime);
               } catch (InterruptedException var11) {
                  LOG.debug("Interrupted while waiting for new files: {}", var11.getMessage());
               }

               return lastSourceOffset == null ? "" : lastSourceOffset;
            }
         } while(!this.isBlobEligible(this.blob, minTimestamp, blobGeneratedId, fileOffset));

         fileOffset = blobGeneratedId.equals(this.blob.getGeneratedId()) ? fileOffset : "0";
         blobGeneratedId = this.blob.getGeneratedId();
         if (this.gcsOriginConfig.dataFormat == DataFormat.WHOLE_FILE) {
            GCSFileRef.Builder gcsFileRefBuilder = ((GCSFileRef.Builder)((GCSFileRef.Builder)((GCSFileRef.Builder)((GCSFileRef.Builder)(new GCSFileRef.Builder()).bufferSize(this.gcsOriginConfig.dataParserFormatConfig.wholeFileMaxObjectLen)).createMetrics(true)).totalSizeInBytes(this.blob.getSize())).rateLimit(FileRefUtil.evaluateAndGetRateLimit(this.rateLimitElEval, this.rateLimitElVars, this.gcsOriginConfig.dataParserFormatConfig.rateLimit))).blob(this.blob);
            if (this.gcsOriginConfig.dataParserFormatConfig.verifyChecksum) {
               gcsFileRefBuilder = (GCSFileRef.Builder)((GCSFileRef.Builder)((GCSFileRef.Builder)gcsFileRefBuilder.verifyChecksum(true)).checksum(Hex.encodeHexString(Base64.getDecoder().decode(this.blob.getMd5())))).checksumAlgorithm(HashType.MD5);
            }

            Map<String, Object> metadata = new HashMap();
            metadata.put("bucket", this.blob.getBucket());
            metadata.put("file", this.blob.getName());
            metadata.put("size", this.blob.getSize());
            Optional.ofNullable(this.blob.getMetadata()).ifPresent(metadata::putAll);
            this.parser = this.gcsOriginConfig.dataParserFormatConfig.getParserFactory().getParser(blobGeneratedId, metadata, gcsFileRefBuilder.build());
         } else if (this.gcsOriginConfig.dataFormat == DataFormat.PARQUET) {
            Map metadata = new HashMap();
            metadata.put("size", this.blob.getSize());
            FileRef fileRef = new FileRef(0) {
               public Set getSupportedStreamClasses() {
                  return ImmutableSet.of(InputStream.class);
               }

               public AutoCloseable createInputStream(ProtoConfigurableEntity.Context context, Class aClass) {
                  return Channels.newInputStream(GoogleCloudStorageSource.this.blob.reader(new Blob.BlobSourceOption[0]));
               }
            };
            this.parser = this.gcsOriginConfig.dataParserFormatConfig.getParserFactory().getParser(blobGeneratedId, metadata, fileRef);
         } else {
            this.parser = this.gcsOriginConfig.dataParserFormatConfig.getParserFactory().getParser(blobGeneratedId, Channels.newInputStream(this.blob.reader(new Blob.BlobSourceOption[0])), fileOffset);
         }

         minTimestamp = this.blob.getUpdateTime();
      }

      try {
         int recordCount = 0;

         while(recordCount < maxBatchSize) {
            try {
               Record record = this.parser.parse();
               if (record == null) {
                  fileOffset = "-1";
                  IOUtils.closeQuietly(this.parser);
                  this.parser = null;
                  ++this.noMoreDataFileCount;

                  try {
                     this.postProcessBlob(this.postProcessingBlobHandler);
                     break;
                  } catch (StorageException var14) {
                     LOG.error("Error post processing {}. Reason: ", blobGeneratedId, var14);
                     ((Source.Context)this.getContext()).reportError(Errors.GCS_10, new Object[]{blobGeneratedId, var14});
                     break;
                  } catch (Exception var15) {
                     throw new StageException(Errors.GCS_12, new Object[]{"GCS-Read", var15.toString(), var15});
                  }
               }

               batchMaker.addRecord(record, new String[0]);
               fileOffset = this.parser.getOffset();
               ++this.noMoreDataRecordCount;
               ++recordCount;
            } catch (RecoverableDataParserException var17) {
               LOG.error("Error when parsing record from object '{}' at offset '{}'. Reason: ", new Object[]{blobGeneratedId, fileOffset, var17});
               ((Source.Context)this.getContext()).toError(var17.getUnparsedRecord(), var17.getErrorCode(), var17.getParams());
            }
         }
      } catch (DataParserException | IOException var18) {
         LOG.error("Error when parsing records from Object '{}'. Moving to next file. Reason: ", blobGeneratedId, var18);
         ((Source.Context)this.getContext()).reportError(Errors.GCS_00, new Object[]{blobGeneratedId, fileOffset, var18});
         fileOffset = "-1";
         ++this.noMoreDataErrorCount;

         try {
            this.postProcessBlob(this.postProcessingErrorBlobHandler);
         } catch (StorageException var12) {
            LOG.error("Error handling failed for {}. Reason: ", blobGeneratedId, var18);
            ((Source.Context)this.getContext()).reportError(Errors.GCS_06, new Object[]{blobGeneratedId, var12});
         } catch (Exception var13) {
            throw new StageException(Errors.GCS_12, new Object[]{"GCS-Read", var13.toString(), var13});
         }
      }

      return String.format("%d::%s::%s", minTimestamp, fileOffset, blobGeneratedId);
   }

   void poolForFiles(long minTimeStamp, String currentBlobGeneratedId, String currentFileOffset) throws Exception {
      AtomicReference<Page<Blob>> blobs = new AtomicReference();
      this.retryPolicy.retry(() -> {
         blobs.set(this.storage.list(this.gcsOriginConfig.bucketTemplate, new Storage.BlobListOption[]{BlobListOption.prefix(GcsUtil.normalizePrefix(this.gcsOriginConfig.commonPrefix))}));
      });

      (blobs.get()).iterateAll().forEach((blob) -> {
         if (this.isBlobEligible(blob, minTimeStamp, currentBlobGeneratedId, currentFileOffset)) {
            this.minMaxPriorityQueue.add(blob);
         }

      });
   }

   void postProcessBlob(GCSObjectPostProcessingHandler postProcessingHandler) throws Exception {
      this.retryPolicy.retry(() -> {
         postProcessingHandler.postProcessBlob(this.blob.getBlobId());
      });
   }

   private boolean isBlobEligible(Blob blob, long minTimeStamp, String currentBlobGeneratedId, String currentFileOffset) {
      String blobName = blob.getName();
      String prefixToMatch = blobName.substring(GcsUtil.normalizePrefix(this.gcsOriginConfig.commonPrefix).length(), blobName.length());
      return blob.getSize() > 0L && (blob.getUpdateTime() > minTimeStamp || blob.getUpdateTime() == minTimeStamp && blob.getGeneratedId().compareTo(currentBlobGeneratedId) > 0 || blob.getGeneratedId().equals(currentBlobGeneratedId) && !"-1".equals(currentFileOffset)) && this.antPathMatcher.match(this.gcsOriginConfig.prefixPattern, prefixToMatch);
   }

   private long getMinTimestampFromOffset(String offset) {
      return Long.valueOf(offset.split("::", 3)[0]);
   }

   private String getFileOffsetFromOffset(String offset) {
      return offset.split("::", 3)[1];
   }

   private String getBlobIdFromOffset(String offset) {
      String[] splitOffset = offset.split("::");
      return splitOffset[splitOffset.length - 1];
   }

   public void setStorage(Storage storage) {
      this.storage = storage;
   }

   public void setBlob(Blob blob) {
      this.blob = blob;
   }

   public void destroy() {
      IOUtils.closeQuietly(this.parser);
      this.blob = null;
   }
}
