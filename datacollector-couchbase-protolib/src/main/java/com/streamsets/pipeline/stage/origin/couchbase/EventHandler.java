package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class EventHandler {
   private final PushSource.Context context;
   protected final AtomicBoolean noMoreDataSent;
   protected final Map stateMap;

   public EventHandler(PushSource.Context context, List locations) {
      this.context = context;
      this.stateMap = new ConcurrentHashMap(locations.size());
      this.noMoreDataSent = new AtomicBoolean(false);
      Iterator var3 = locations.iterator();

      while(var3.hasNext()) {
         CouchbaseLocationSelect location = (CouchbaseLocationSelect)var3.next();
         this.stateMap.put(location, new LocationEventState());
      }

   }

   public void noMoreData(CouchbaseLocationSelect location, long recordCount) {
      synchronized((LocationEventState)this.stateMap.get(location)) {
         LocationEventState state = (LocationEventState)this.stateMap.get(location);
         state.noMoreData();
         if (((LocationEventState)this.stateMap.get(location)).canSendNoMoreData()) {
            state.setRecordCount(recordCount);
            BatchContext batchContext = this.context.startBatch();
            this.sendNoMoreBucketDataEvent(batchContext, location, state.recordCount);
            state.noMoreDataSent = true;
            if (!this.noMoreDataSent.get() && this.isEveryLocationNoMoreData()) {
               this.sendNoMoreDataEvent(batchContext, this.getGlobalCount());
               this.noMoreDataSent.set(true);
            }

            this.context.processBatch(batchContext);
         }

      }
   }

   public void resetNoMoreData(CouchbaseLocationSelect location) {
      synchronized((LocationEventState)this.stateMap.get(location)) {
         ((LocationEventState)this.stateMap.get(location)).reset();
         this.noMoreDataSent.set(false);
      }
   }

   private void sendNoMoreBucketDataEvent(BatchContext batchContext, CouchbaseLocationSelect location, long recordCount) {
      NoMoreBucketDataEvent.EVENT_CREATOR.create(this.context, batchContext).with("scope", location.getScope()).with("collection", location.getCollection()).with("bucket", location.getBucket()).with("documents", recordCount).createAndSend();
   }

   private void sendNoMoreDataEvent(BatchContext batchContext, long recordCount) {
      NoMoreDataEvent.EVENT_CREATOR.create(this.context, batchContext).with("record-count", recordCount).createAndSend();
   }

   protected long getGlobalCount() {
      AtomicLong count = new AtomicLong(0L);
      this.stateMap.forEach((location, state) -> {
         count.addAndGet(state.recordCount);
      });
      return count.get();
   }

   protected boolean isEveryLocationNoMoreData() {
      Iterator var1 = this.stateMap.values().iterator();

      LocationEventState state;
      do {
         if (!var1.hasNext()) {
            return true;
         }

         state = (LocationEventState)var1.next();
      } while(state.noMoreData);

      return false;
   }

   protected static class LocationEventState {
      protected boolean noMoreData = false;
      protected boolean noMoreDataSent = false;
      protected long recordCount = 0L;

      public LocationEventState() {
      }

      private boolean canSendNoMoreData() {
         return this.noMoreData && !this.noMoreDataSent;
      }

      public void reset() {
         this.noMoreData = false;
         if (this.noMoreDataSent) {
            this.recordCount = 0L;
         }

         this.noMoreDataSent = false;
      }

      public void noMoreData() {
         this.noMoreData = true;
      }

      public void setRecordCount(long recordCount) {
         this.recordCount = recordCount;
      }
   }
}
