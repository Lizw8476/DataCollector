package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.event.EventCreator;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpoolDirBaseContext {
   private static final Logger LOG = LoggerFactory.getLogger(SpoolDirBaseContext.class);
   private final SpoolDirRunnableContext[] shouldSendNoMoreDataEventArray;
   private final PushSource.Context context;
   private volatile boolean noMoreDataSent;

   public SpoolDirBaseContext(PushSource.Context context, int numThreads) {
      this.context = context;
      this.noMoreDataSent = false;
      this.shouldSendNoMoreDataEventArray = new SpoolDirRunnableContext[numThreads];

      for(int i = 0; i < this.shouldSendNoMoreDataEventArray.length; ++i) {
         this.shouldSendNoMoreDataEventArray[i] = new SpoolDirRunnableContext();
      }

   }

   public boolean getNoMoreData(int threadNumber) {
      return this.shouldSendNoMoreDataEventArray[threadNumber].shouldSendNoMoreData();
   }

   public synchronized BatchContext setNoMoreData(int threadNumber, boolean noMoreData, BatchContext batchContext, long noMoreDataRecordCount, long noMoreDataErrorCount, long noMoreDataFileCount) {
      LOG.debug("Setting no more data to {} in SpoolDirBaseContext for thread {}", noMoreData, threadNumber);
      SpoolDirRunnableContext spoolDirRunnableContext = this.shouldSendNoMoreDataEventArray[threadNumber];
      spoolDirRunnableContext.setShouldSendNoMoreData(noMoreData);
      spoolDirRunnableContext.addToNoMoreDataRecordCount(noMoreDataRecordCount);
      spoolDirRunnableContext.addToNoMoreDataErrorCount(noMoreDataErrorCount);
      spoolDirRunnableContext.addToNoMoreDataFileCount(noMoreDataFileCount);
      this.shouldSendNoMoreDataEventArray[threadNumber] = spoolDirRunnableContext;
      if (noMoreData && !this.noMoreDataSent) {
         boolean shouldSendNoMoreData = true;

         for(int i = 0; i < this.shouldSendNoMoreDataEventArray.length && shouldSendNoMoreData; ++i) {
            if (!this.shouldSendNoMoreDataEventArray[i].shouldSendNoMoreData()) {
               shouldSendNoMoreData = false;
            }
         }

         if (shouldSendNoMoreData) {
            long aggregatedNoMoreDataRecordCount = 0L;
            long aggregatedNoMoreDataErrorCount = 0L;
            long aggregatedNoMoreDataFileCount = 0L;
            SpoolDirRunnableContext[] var18 = this.shouldSendNoMoreDataEventArray;
            int var19 = var18.length;

            for(int var20 = 0; var20 < var19; ++var20) {
               SpoolDirRunnableContext runnableContext = var18[var20];
               aggregatedNoMoreDataRecordCount += runnableContext.getNoMoreDataRecordCount();
               aggregatedNoMoreDataErrorCount += runnableContext.getNoMoreDataErrorCount();
               aggregatedNoMoreDataFileCount += runnableContext.getNoMoreDataFileCount();
            }

            LOG.info("Sending no-more-data event: records:{}, errors:{}, files:{} ", new Object[]{aggregatedNoMoreDataRecordCount, aggregatedNoMoreDataErrorCount, aggregatedNoMoreDataFileCount});
            Preconditions.checkNotNull(NoMoreDataEvent.EVENT_CREATOR);
            Preconditions.checkNotNull(this.context);
            if (batchContext == null) {
               batchContext = this.context.startBatch();
            }

            EventCreator.EventBuilder builder = NoMoreDataEvent.EVENT_CREATOR.create(this.context, batchContext);
            Preconditions.checkNotNull(builder);
            builder.with("record-count", aggregatedNoMoreDataRecordCount).with("error-count", aggregatedNoMoreDataErrorCount).with("file-count", aggregatedNoMoreDataFileCount).createAndSend();
            this.clearCounters();
            this.noMoreDataSent = true;
         }
      } else if (!noMoreData) {
         this.noMoreDataSent = false;
      }

      return batchContext;
   }

   boolean isNoMoreDataSent() {
      return this.noMoreDataSent;
   }

   private void clearCounters() {
      Arrays.stream(this.shouldSendNoMoreDataEventArray).forEach(SpoolDirRunnableContext::resetCounters);
   }
}
