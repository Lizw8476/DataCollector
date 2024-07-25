package com.streamsets.pipeline.stage.origin.s3;

import com.amazonaws.AmazonClientException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.codahale.metrics.Meter;
import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.util.AntPathMatcher;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import java.util.Date;
import java.util.Iterator;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class S3Spooler {
   private static final Logger LOG = LoggerFactory.getLogger(S3Spooler.class);
   private final PushSource.Context context;
   private final S3ConfigBean s3ConfigBean;
   private final AmazonS3 s3Client;
   private AntPathMatcher pathMatcher;
   private AtomicBoolean filling;
   private volatile S3Offset lastElementAddedToQueue;
   private volatile boolean newDataAfterEventSent;
   private volatile S3ObjectSummary currentObject;
   private ArrayBlockingQueue objectQueue;
   private Meter spoolQueueMeter;

   public S3Spooler(PushSource.Context context, S3ConfigBean s3ConfigBean) {
      this.context = context;
      this.s3ConfigBean = s3ConfigBean;
      this.s3Client = s3ConfigBean.s3Config.getS3Client();
      this.lastElementAddedToQueue = null;
      this.newDataAfterEventSent = true;
   }

   public void init() {
      try {
         this.filling = new AtomicBoolean(false);
         this.objectQueue = new ArrayBlockingQueue(this.s3ConfigBean.s3FileConfig.poolSize);
         this.spoolQueueMeter = this.context.createMeter("spoolQueue");
         this.pathMatcher = new AntPathMatcher(this.s3ConfigBean.s3Config.delimiter);
      } catch (Exception var2) {
         throw new RuntimeException(var2);
      }
   }

   public void destroy() {
      if (this.objectQueue != null) {
         this.objectQueue.clear();
         this.objectQueue = null;
      }

   }

   private void findAndQueueObjects(AmazonS3Source amazonS3Source, BatchContext batchContext) throws AmazonClientException {
      S3Offset s3offset;
      if (this.lastElementAddedToQueue != null) {
         s3offset = this.lastElementAddedToQueue;
      } else {
         s3offset = amazonS3Source.getLatestOffset();
      }

      S3Summary s3Summary = new S3Summary();
      if (!AWSUtil.containsWildcard(this.s3ConfigBean.s3FileConfig.prefixPattern)) {
         try {
            s3Summary = AmazonS3Util.getObjectNoWildcard(this.s3Client, this.s3ConfigBean, s3offset, this.s3ConfigBean.s3Config.commonPrefix + this.s3ConfigBean.s3FileConfig.prefixPattern, this.context);
         } catch (Exception var7) {
            if (!var7.getMessage().contains("The specified key does not exist.")) {
               throw var7;
            }

            LOG.warn("Object '{}' not found", this.s3ConfigBean.s3Config.commonPrefix + this.s3ConfigBean.s3FileConfig.prefixPattern);
         }
      } else {
         ObjectOrdering objectOrdering = this.s3ConfigBean.s3FileConfig.objectOrdering;
         switch (objectOrdering) {
            case TIMESTAMP:
               s3Summary = AmazonS3Util.listObjectsChronologically(this.s3Client, this.s3ConfigBean, this.pathMatcher, s3offset, this.objectQueue.remainingCapacity());
               break;
            case LEXICOGRAPHICAL:
               s3Summary = AmazonS3Util.listObjectsLexicographically(this.s3Client, this.s3ConfigBean, this.pathMatcher, s3offset, this.objectQueue.remainingCapacity(), this.context);
               break;
            default:
               throw new IllegalArgumentException("Unknown ordering: " + objectOrdering.getLabel());
         }
      }

      Iterator var8 = s3Summary.getS3ObjectSummaries().iterator();

      while(var8.hasNext()) {
         S3ObjectSummary objectSummary = (S3ObjectSummary)var8.next();
         this.addObjectToQueue(objectSummary);
      }

      this.spoolQueueMeter.mark((long)this.objectQueue.size());
      LOG.debug("Found '{}' files", this.objectQueue.size());
      if (s3Summary.hasObjectSummaries()) {
         S3ObjectSummary s3ObjectSummary = (S3ObjectSummary)s3Summary.getS3ObjectSummaries().get(s3Summary.getNumSummaries() - 1);
         this.lastElementAddedToQueue = new S3Offset(s3ObjectSummary.getKey(), "-1", s3ObjectSummary.getETag(), String.valueOf(s3ObjectSummary.getLastModified().getTime()));
         this.restartNoMoreDataEventIfNeeded(amazonS3Source);
      } else if (s3Summary.hasPendingFiles()) {
         this.restartNoMoreDataEventIfNeeded(amazonS3Source);
      } else if (this.newDataAfterEventSent) {
         this.newDataAfterEventSent = !amazonS3Source.sendNoMoreDataEvent(batchContext);
      }

   }

   private void restartNoMoreDataEventIfNeeded(AmazonS3Source amazonS3Source) {
      if (!this.newDataAfterEventSent) {
         amazonS3Source.restartNoMoreDataEvent();
         this.newDataAfterEventSent = true;
      }

   }

   private void addObjectToQueue(S3ObjectSummary objectSummary) {
      Preconditions.checkNotNull(objectSummary, "file cannot be null");
      if (objectSummary.getKey().endsWith("/")) {
         LOG.warn("Object '{}' is a directory, ignoring", objectSummary.getKey());
      } else if (!this.objectQueue.contains(objectSummary)) {
         this.objectQueue.add(objectSummary);
         this.spoolQueueMeter.mark((long)this.objectQueue.size());
      } else {
         LOG.warn("Object '{}' already in queue, ignoring", objectSummary.getKey());
      }

   }

   public S3ObjectSummary poolForObject(AmazonS3Source amazonS3Source, long wait, TimeUnit timeUnit, BatchContext batchContext) throws InterruptedException, AmazonClientException {
      Preconditions.checkArgument(wait >= 0L, "wait must be zero or greater");
      Preconditions.checkNotNull(timeUnit, "timeUnit cannot be null");
      if (this.objectQueue.isEmpty() && this.filling.compareAndSet(false, true)) {
         this.findAndQueueObjects(amazonS3Source, batchContext);
         this.filling.set(false);
      }

      S3ObjectSummary next = null;

      try {
         next = (S3ObjectSummary)this.context.localIdleCall(() -> {
            return (S3ObjectSummary)this.objectQueue.poll(wait, timeUnit);
         }, (i) -> {
            return i == null;
         }, "Polling for file, waiting up to '{}'ms", new Object[]{TimeUnit.MILLISECONDS.convert(wait, timeUnit)});
      } catch (RuntimeException var11) {
         next = null;
      } finally {
         LOG.debug("Polling for file returned '{}'", next);
         if (next != null) {
            this.currentObject = next;
         }

      }

      return next;
   }

   void postProcessOrErrorHandle(String postProcessObjectKey, PostProcessingOptions postProcessing, String postProcessBucket, String postProcessFolder, S3ArchivingOption archivingOption) {
      switch (postProcessing) {
         case NONE:
            break;
         case DELETE:
            this.delete(postProcessObjectKey);
            break;
         case ARCHIVE:
            this.archive(postProcessObjectKey, postProcessBucket, postProcessFolder, archivingOption);
            break;
         default:
            throw new IllegalStateException("Invalid post processing option : " + this.s3ConfigBean.postProcessingConfig.postProcessing.name());
      }

   }

   private void archive(String postProcessObjectKey, String postProcessBucket, String postProcessFolder, S3ArchivingOption archivingOption) {
      boolean isMove = true;
      String destBucket = this.s3ConfigBean.s3Config.bucket;
      switch (archivingOption) {
         case MOVE_TO_PREFIX:
            break;
         case MOVE_TO_BUCKET:
            destBucket = postProcessBucket;
            break;
         case COPY_TO_PREFIX:
            isMove = false;
            break;
         case COPY_TO_BUCKET:
            isMove = false;
            destBucket = postProcessBucket;
            break;
         default:
            throw new IllegalStateException("Invalid Archive option : " + archivingOption.name());
      }

      String srcObjKey = postProcessObjectKey.substring(postProcessObjectKey.lastIndexOf(this.s3ConfigBean.s3Config.delimiter) + 1);
      String destKey = postProcessFolder + srcObjKey;
      AmazonS3Util.copy(this.s3Client, this.s3ConfigBean.s3Config.bucket, postProcessObjectKey, destBucket, destKey, isMove);
   }

   private void delete(String postProcessObjectKey) {
      LOG.debug("Deleting previous file '{}'", postProcessObjectKey);
      this.s3Client.deleteObject(this.s3ConfigBean.s3Config.bucket, postProcessObjectKey);
   }

   public void handleCurrentObjectAsError() {
      if (this.currentObject != null) {
         Utils.checkNotNull(this.s3ConfigBean.errorConfig, "s3ConfigBean.errorConfig");
         this.postProcessOrErrorHandle(this.currentObject.getKey(), this.s3ConfigBean.errorConfig.errorHandlingOption, this.s3ConfigBean.errorConfig.errorBucket, this.s3ConfigBean.errorConfig.errorPrefix, this.s3ConfigBean.errorConfig.archivingOption);
         this.currentObject = null;
      } else {
         LOG.debug("Current object is null");
      }

   }

   public void postProcessOlderObjectIfNeeded(S3Offset s3Offset) {
      if (!Strings.isNullOrEmpty(s3Offset.getKey()) && "-1".equals(s3Offset.getOffset())) {
         LOG.info("Post processing check for {}", s3Offset.getKey());
         boolean objectExists = (Boolean)this.context.remoteIdleCall(() -> {
            return this.s3Client.doesObjectExist(this.s3ConfigBean.s3Config.bucket, s3Offset.getKey());
         }, (i) -> {
            return !i;
         }, "Check if object {} exists in bucket {}", new Object[]{s3Offset.getKey(), this.s3ConfigBean.s3Config.bucket});
         if (objectExists) {
            ObjectMetadata metadata = this.s3Client.getObjectMetadata(this.s3ConfigBean.s3Config.bucket, s3Offset.getKey());
            if (metadata != null && metadata.getLastModified().compareTo(new Date(Long.parseLong(s3Offset.getTimestamp()))) == 0) {
               this.postProcessOrErrorHandle(s3Offset.getKey(), this.s3ConfigBean.postProcessingConfig.postProcessing, this.s3ConfigBean.postProcessingConfig.postProcessBucket, this.s3ConfigBean.postProcessingConfig.postProcessPrefix, this.s3ConfigBean.postProcessingConfig.archivingOption);
            }

            this.currentObject = null;
         }
      }

   }
}
