package com.streamsets.pipeline.stage.origin.s3;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.util.AntPathMatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class AmazonS3SourceImpl extends AbstractAmazonS3Source implements AmazonS3Source {
   private volatile Map offsetsMap = new ConcurrentHashMap();
   volatile Queue orphanThreads = new LinkedList();
   private AtomicBoolean noMoreDataEventSent = new AtomicBoolean(false);
   private AtomicLong noMoreDataRecordCount = new AtomicLong();
   private AtomicLong noMoreDataErrorCount = new AtomicLong();
   private AtomicLong noMoreDataFileCount = new AtomicLong();
   private Map<String, Long> fileFinishedRecordCount = new HashMap<>();
   private Map<String, Long> fileFinishedErrorCount = new HashMap<>();
   private PushSource.Context context;

   AmazonS3SourceImpl(S3ConfigBean s3ConfigBean) {
      super(s3ConfigBean);
   }

   public void handleOffset(Map lastSourceOffset, PushSource.Context context) throws StageException {
      this.context = context;
      int threadCount = 0;
      if (lastSourceOffset.containsKey("$com.streamsets.datacollector.pollsource.offset$")) {
         this.offsetsMap.put(Integer.valueOf(threadCount), S3Offset.fromString((String)lastSourceOffset.get("$com.streamsets.datacollector.pollsource.offset$")));
         context.commitOffset("$com.streamsets.datacollector.pollsource.offset$", null);
      } else {
         this.createInitialOffsetsMap(lastSourceOffset);
      }

   }

   @VisibleForTesting
   void createInitialOffsetsMap(Map lastSourceOffset) throws StageException {
      List unorderedListOfOffsets = new ArrayList();
      AntPathMatcher pathMatcher = new AntPathMatcher(this.s3ConfigBean.s3Config.delimiter);
      String prefixPattern = this.s3ConfigBean.s3Config.commonPrefix + this.s3ConfigBean.s3FileConfig.prefixPattern;
      Iterator var5 = lastSourceOffset.values().iterator();

      while(var5.hasNext()) {
         String offset = (String)var5.next();
         S3Offset s3Offset = S3Offset.fromString(offset);
         if (pathMatcher.match(prefixPattern, s3Offset.getKey())) {
            unorderedListOfOffsets.add(s3Offset);
         }
      }

      List orderedListOfOffsets = this.orderOffsets(unorderedListOfOffsets);
      int threadCount = 0;

      for(Iterator var11 = orderedListOfOffsets.iterator(); var11.hasNext(); ++threadCount) {
         S3Offset s3Offset = (S3Offset)var11.next();
         if (threadCount <= this.s3ConfigBean.numberOfThreads) {
            this.offsetsMap.put(threadCount, s3Offset);
         } else {
            this.offsetsMap.put(threadCount, s3Offset);
            this.orphanThreads.add(s3Offset);
         }
      }

   }

   @VisibleForTesting
   List orderOffsets(List offsetsList) {
      ObjectOrdering objectOrdering = this.s3ConfigBean.s3FileConfig.objectOrdering;
      switch (objectOrdering) {
         case TIMESTAMP:
            offsetsList.sort(Comparator.comparing(S3Offset::getTimestamp));
            break;
         case LEXICOGRAPHICAL:
            offsetsList.sort(Comparator.comparing(S3Offset::getKey));
            break;
         default:
            throw new IllegalArgumentException("Unknown ordering: " + objectOrdering.getLabel());
      }

      return offsetsList;
   }

   public void updateOffset(Integer runnerId, S3Offset s3Offset) {
      if (s3Offset != null && s3Offset.getKey() != null) {
         if (!this.isKeyAlreadyInMap(s3Offset.getKey())) {
            this.offsetsMap.put(runnerId, new S3Offset(s3Offset));
            this.context.commitOffset(String.valueOf(runnerId), s3Offset.toString());
            return;
         }

         S3Offset offset = this.getOffsetFromGivenKey(s3Offset.getKey());
         long offsetVal = AmazonS3Util.parseOffset(offset);
         long s3offsetVal = AmazonS3Util.parseOffset(s3Offset);
         if (!offset.getOffset().equals("-1") && (s3Offset.getOffset().equals("-1") || s3offsetVal > offsetVal)) {
            this.offsetsMap.put(runnerId, new S3Offset(s3Offset));
            this.context.commitOffset(String.valueOf(runnerId), s3Offset.toString());
         }
      }

   }

   private S3Offset getOffsetFromGivenKey(String key) {
      Iterator var2 = this.offsetsMap.values().iterator();

      S3Offset offset;
      do {
         if (!var2.hasNext()) {
            return null;
         }

         offset = (S3Offset)var2.next();
      } while(offset.getKey() == null || !offset.getKey().equals(key));

      return new S3Offset(offset);
   }

   private boolean isKeyAlreadyInMap(String key) {
      boolean exists = true;
      if (this.getOffsetFromGivenKey(key) == null) {
         exists = false;
      }

      return exists;
   }

   public S3Offset getOffset(Integer runnerId) {
      S3Offset currentOffset = (S3Offset)this.offsetsMap.get(runnerId);
      S3Offset offset;
      if (currentOffset != null && currentOffset.getOffset().equals("-1") && !this.orphanThreads.isEmpty()) {
         offset = (S3Offset)this.orphanThreads.poll();
         offset = offset != null ? offset : new S3Offset("", "0", "", "0");
         this.offsetsMap.put(runnerId, offset);
      } else {
         offset = (S3Offset)this.offsetsMap.computeIfAbsent(runnerId, (k) -> {
            return new S3Offset("", "0", "", "0");
         });
      }

      return new S3Offset(offset);
   }

   public S3Offset getLatestOffset() {
      List orderedOffsets = this.orderOffsets(new ArrayList(this.offsetsMap.values()));
      return (S3Offset)orderedOffsets.get(orderedOffsets.size() - 1);
   }

   public long incrementNoMoreDataRecordCount() {
      return this.noMoreDataRecordCount.incrementAndGet();
   }

   public long incrementNoMoreDataErrorCount() {
      return this.noMoreDataErrorCount.incrementAndGet();
   }

   public long incrementNoMoreDataFileCount() {
      return this.noMoreDataFileCount.incrementAndGet();
   }

   public boolean sendNoMoreDataEvent(BatchContext batchContext) {
      boolean eventSent = false;
      if (this.allFilesAreFinished() && !this.noMoreDataEventSent.getAndSet(true)) {
         NoMoreDataEvent.EVENT_CREATOR.create(this.context, batchContext).with("record-count", this.noMoreDataRecordCount.get()).with("error-count", this.noMoreDataErrorCount.get()).with("file-count", this.noMoreDataFileCount.get()).createAndSend();
         this.noMoreDataRecordCount.set(0L);
         this.noMoreDataErrorCount.set(0L);
         this.noMoreDataFileCount.set(0L);
         eventSent = true;
      }

      return eventSent;
   }

   public void restartNoMoreDataEvent() {
      this.noMoreDataEventSent.set(false);
   }

   public long incrementFileFinishedRecordCounter(String filename) {
      return (Long)this.fileFinishedRecordCount.merge(filename, 1L, Long::sum);
   }

   public long incrementFileFinishedErrorCounter(String filename) {
      return (Long)this.fileFinishedErrorCount.merge(filename, 1L, Long::sum);
   }

   public void sendNewFileEvent(String filename, BatchContext batchContext) {
      NewFileEvent.EVENT_CREATOR.create(this.context, batchContext).with("filepath", filename).createAndSend();
   }

   public void sendFileFinishedEvent(String filename, BatchContext batchContext) {
      long records = this.fileFinishedRecordCount.containsKey(filename) ? (Long)this.fileFinishedRecordCount.get(filename) : 0L;
      long errors = this.fileFinishedErrorCount.containsKey(filename) ? (Long)this.fileFinishedErrorCount.get(filename) : 0L;
      FinishedFileEvent.EVENT_CREATOR.create(this.context, batchContext).with("filepath", filename).with("record-count", records).with("error-count", errors).createAndSend();
      this.destroyFileCounters(filename);
   }

   private void destroyFileCounters(String filename) {
      this.fileFinishedRecordCount.remove(filename);
      this.fileFinishedErrorCount.remove(filename);
   }

   @VisibleForTesting
   boolean allFilesAreFinished() {
      boolean filesFinished = true;
      Iterator var2 = this.offsetsMap.values().iterator();

      while(var2.hasNext()) {
         S3Offset s3Offset = (S3Offset)var2.next();
         if (s3Offset.representsFile()) {
            filesFinished = s3Offset.getOffset().equals("-1");
            if (!filesFinished) {
               break;
            }
         }
      }

      return filesFinished;
   }

   @VisibleForTesting
   public Map getOffsetsMap() {
      Map offsetsCopy = new HashMap();
      Iterator var2 = this.offsetsMap.keySet().iterator();

      while(var2.hasNext()) {
         Integer offset = (Integer)var2.next();
         offsetsCopy.put(offset, (S3Offset)this.offsetsMap.get(offset));
      }

      return offsetsCopy;
   }
}
