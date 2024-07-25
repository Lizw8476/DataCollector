package com.streamsets.pipeline.stage.origin.couchbase;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocation;
import com.streamsets.pipeline.lib.offset.OffsetManager;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CouchbaseOffsetManager {
   private static final Logger LOG = LoggerFactory.getLogger(CouchbaseOffsetManager.class);
   private static final String OFFSET_THREAD = "0";
   private final PushSource.Context context;
   private final CouchbaseSourceAccessor accessor;
   private final EventHandler eventHandler;
   private Map offsets;
   private CouchbaseSimpleOffset currentOffset;
   private Iterator offsetIterator;
   @VisibleForTesting
   protected OffsetManager offsetManager;

   @VisibleForTesting
   protected Map getOffsets() {
      return this.offsets;
   }

   public CouchbaseOffsetManager(PushSource.Context context, CouchbaseSourceAccessor accessor, EventHandler eventHandler) {
      this.context = context;
      this.accessor = accessor;
      this.eventHandler = eventHandler;
      this.offsetManager = new OffsetManager(CouchbaseOffset.class, CouchbaseSource.class, new HashMap());
   }

   public void init(Map lastSourceOffset, List locations) {
      this.offsetManager.deserialize((String)lastSourceOffset.get("0"));
      CouchbaseOffset previousOffset = new CouchbaseOffset();
      previousOffset.fromOffset((CouchbaseOffset)this.offsetManager.getCurrentOffsetEntity());
      LOG.debug("Current offset {}", previousOffset);
      this.offsets = new TreeMap(CouchbaseLocation::compareTo);

      CouchbaseLocationSelect location;
      CouchbaseSimpleOffset offset;
      for(Iterator var4 = locations.iterator(); var4.hasNext(); this.offsets.put(location, offset)) {
         location = (CouchbaseLocationSelect)var4.next();
         long locationSize = this.accessor.countRowsQuery(location);
         CouchbaseSimpleOffset previousSimpleOffset = previousOffset.get(location);
         offset = new CouchbaseSimpleOffset();
         offset.setLocation(location).setSize(locationSize);
         if (previousSimpleOffset == null) {
            LOG.debug("No offset found for {}.", location);
         } else if (previousSimpleOffset.getLocation().equalsLocation(location) && !previousSimpleOffset.getLocation().equalsConditions(location)) {
            LOG.warn("Found offset {} for configuration {} with mismatching WHERE or ORDER BY. Ignoring offset...", offset, location);
         } else {
            LOG.info("Offset {} found for current location configuration {}", previousOffset, location);
            offset.fromOffset(previousSimpleOffset);
         }
      }

      this.offsets = Collections.unmodifiableMap(this.offsets);
      LOG.info("{} Couchbase buckets retrieved from the configuration are going to be queried: {}", this.offsets.size(), this.offsets);
      this.currentOffset = this.getNextOffset();
      ((CouchbaseOffset)this.offsetManager.getCurrentOffsetEntity()).fromMap(this.offsets);
   }

   public synchronized Request get(int batchSize) {
      long offset;
      if (!this.currentOffset.hasMoreData()) {
         this.currentOffset = this.getNextOffset();
         offset = this.accessor.countRowsQuery(this.currentOffset.getLocation());
         if (this.currentOffset.getSize() < offset) {
            LOG.info("New unprocessed documents {}-{} found in {}", new Object[]{this.currentOffset.getOffset(), offset, this.currentOffset.getLocation()});
            this.currentOffset.setSize(offset);
            this.eventHandler.resetNoMoreData(this.currentOffset.getLocation());
         } else if (this.currentOffset.getSize() > offset) {
            long removed = this.currentOffset.getSize() - offset;
            LOG.info("{} documents were removed while processing {}. Resetting offset to fit bucket size.", removed, this.currentOffset.getLocation());
            long newOffset = Long.max(0L, this.currentOffset.getOffset() - removed);
            this.currentOffset.setSize(offset).setOffset(newOffset);
         }
      }

      if (!this.currentOffset.getUnprocessedOffsets().isEmpty()) {
         Map.Entry unprocessedOffset = (Map.Entry)this.currentOffset.getUnprocessedOffsets().entrySet().iterator().next();
         offset = (Long)unprocessedOffset.getKey();
         if (offset < this.currentOffset.getSize()) {
            batchSize = Integer.min(batchSize, (Integer)unprocessedOffset.getValue());
            this.currentOffset.addUnprocessedOffset(offset + (long)batchSize, (Integer)unprocessedOffset.getValue() - batchSize);
         } else {
            batchSize = 0;
         }

         this.currentOffset.removeUnprocessedOffset(offset);
      } else {
         if (this.currentOffset.hasMoreData()) {
            offset = this.currentOffset.getOffset();
            batchSize = Integer.min(batchSize, this.currentOffset.getRemainingOffset());
         } else {
            offset = this.currentOffset.getOffset();
            batchSize = 0;
         }

         this.currentOffset.incrementOffset((long)batchSize);
      }

      return new Request(this.currentOffset.getLocation(), offset, batchSize);
   }

   public void finish(BatchContext batchContext, Request request, long read) {
      CouchbaseLocationSelect location = request.getLocation();
      synchronized((CouchbaseSimpleOffset)this.offsets.get(location)) {
         CouchbaseSimpleOffset offset = (CouchbaseSimpleOffset)this.offsets.get(location);
         if ((long)request.getBatchSize() != read) {
            LOG.error("Unexpected number of records read: {} of {}. This points to items being removed while processing. Ignoring batch and retrying...", read, request.getBatchSize());
            offset.addUnprocessedOffset(request.getOffset(), request.getBatchSize());
         } else if (!this.context.processBatch(batchContext)) {
            LOG.error("Unexpected error while processing Couchbase batch of {}-{} documents", request.getOffset(), request.getBatchSize());
            if (this.context.getDeliveryGuarantee() == DeliveryGuarantee.AT_LEAST_ONCE) {
               LOG.error("Ignoring batch for location {} and retrying: {}-{}", new Object[]{location, request.getOffset(), request.getBatchSize()});
               offset.addUnprocessedOffset(request.getOffset(), request.getBatchSize());
            }
         } else {
            LOG.info("Processed batch of Couchbase documents {}-{} from {}", new Object[]{request.getOffset(), request.getOffset() + (long)request.getBatchSize(), location});
         }

         ((CouchbaseSimpleOffset)this.offsets.get(location)).notifyAll();
      }

      synchronized(this) {
         this.context.commitOffset("0", this.offsetManager.serialize());
      }
   }

   public void noMoreData(Request request) {
      CouchbaseLocationSelect location = request.getLocation();
      CouchbaseSimpleOffset offset = (CouchbaseSimpleOffset)this.offsets.get(location);
      if (offset.finished()) {
         this.eventHandler.noMoreData(location, offset.getOffset());
      }

   }

   private CouchbaseSimpleOffset getNextOffset() {
      if (this.offsetIterator == null || !this.offsetIterator.hasNext()) {
         this.offsetIterator = this.offsets.values().iterator();
      }

      return (CouchbaseSimpleOffset)this.offsetIterator.next();
   }

   public static class Request {
      private final CouchbaseLocationSelect location;
      private final long offset;
      private final int batchSize;

      public Request(CouchbaseLocationSelect location, long offset, int batchSize) {
         this.location = location;
         this.offset = offset;
         this.batchSize = batchSize;
      }

      public CouchbaseLocationSelect getLocation() {
         return this.location;
      }

      public long getOffset() {
         return this.offset;
      }

      public int getBatchSize() {
         return this.batchSize;
      }
   }
}
