package com.streamsets.pipeline.stage.origin.couchbase;

import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.couchbase.CouchbaseDocument;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocation;
import com.streamsets.pipeline.lib.couchbase.Errors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CouchbaseRunnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(CouchbaseRunnable.class);
   public static final String THREAD_PREFIX = "Couchbase Source Runner - ";
   private static final String LAST_RATE_LIMIT_WAIT_TIME = "Last Rate Limit Wait (sec)";
   private final PushSource.Context context;
   private final int threadNumber;
   private final CouchbaseSourceAccessor accessor;
   private final CouchbaseOffsetManager offsetManager;
   private final RateLimiter queryRateLimiter;
   private final int maxBatchSize;
   private final Map gaugeMap;
   private ErrorRecordHandler errorRecordHandler;

   private CouchbaseRunnable(PushSource.Context context, int threadNumber, CouchbaseSourceAccessor accessor, CouchbaseOffsetManager offsetManager, RateLimiter queryRateLimiter, int maxBatchSize) {
      this.context = context;
      this.threadNumber = threadNumber;
      this.accessor = accessor;
      this.offsetManager = offsetManager;
      this.queryRateLimiter = queryRateLimiter;
      this.maxBatchSize = maxBatchSize;
      this.gaugeMap = (Map)context.createGauge("Couchbase Source Runner - " + threadNumber).getValue();
      CouchbaseGauge.init(this.gaugeMap);
   }

   public void run() {
      String oldThreadName = Thread.currentThread().getName();
      Thread.currentThread().setName("Couchbase Source Runner - " + this.threadNumber);

      try {
         while(!this.context.isStopped()) {
            BatchContext batchContext = this.context.startBatch();
            this.errorRecordHandler = new DefaultErrorRecordHandler(this.context, batchContext);
            CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.REQUESTING_BATCH);
            this.waitIfNeeded();
            CouchbaseOffsetManager.Request request = this.offsetManager.get(this.maxBatchSize);
            if (request.getBatchSize() > 0) {
               this.produce(batchContext, request);
            } else {
               this.offsetManager.noMoreData(request);
            }
         }
      } finally {
         Thread.currentThread().setName(oldThreadName);
      }

   }

   private void produce(BatchContext batchContext, CouchbaseOffsetManager.Request request) {
      LOG.debug("Couchbase batch request {}-{} for {}", new Object[]{request.getOffset(), request.getOffset() + (long)request.getBatchSize(), request.getLocation()});
      BatchMaker batchMaker = batchContext.getBatchMaker();
      CouchbaseLocationSelect location = request.getLocation();
      long offset = request.getOffset();
      int batchSize = request.getBatchSize();

      try {
         CouchbaseGauge.updateLocationGauge(this.gaugeMap, location, offset, offset + (long)batchSize);
         CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.EXECUTING_QUERY);
         List documents = this.accessor.selectRowsQuery(location, batchSize, offset, CouchbaseDocument.class);
         CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.PROCESSING);
         Iterator var9 = documents.iterator();

         while(var9.hasNext()) {
            CouchbaseDocument document = (CouchbaseDocument)var9.next();
            Record record = this.processDocument(document, location);
            if (record != null) {
               batchMaker.addRecord(record, new String[0]);
            }
         }

         LOG.info("Processed {}-{} documents from {}", new Object[]{offset, offset + (long)batchSize, location});
         this.offsetManager.finish(batchContext, request, (long)documents.size());
         CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.BATCH_GENERATED);
      } catch (Exception var15) {
         CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.ERROR);
         throw new StageException(Errors.COUCHBASE_43, new Object[]{location, var15.getMessage(), var15});
      } finally {
         CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.ON_HOLD);
      }

   }

   private Record processDocument(CouchbaseDocument document, CouchbaseLocation location) {
      LOG.trace("Processing document '{}' from bucket {}", document, location);
      Record record = null;

      try {
         String recordId = document.getKeyspace() + "::" + document.getId();
         record = this.context.createRecord(recordId);
         record.set(document.getData());
         record.getHeader().setAttribute("couchbase.cas", Long.toString(document.getCas()));
         record.getHeader().setAttribute("couchbase.expiration", Long.toString((long)document.getExpiration()));
         record.getHeader().setAttribute("couchbase.flags", Integer.toString(document.getFlags()));
         record.getHeader().setAttribute("couchbase.document.id", document.getId());
         record.getHeader().setAttribute("couchbase.keyspace", document.getKeyspace());
         record.getHeader().setAttribute("couchbase.type", document.getType());
         record.getHeader().setAttribute("couchbase.bucket", location.getBucket());
         record.getHeader().setAttribute("couchbase.scope", location.getScope());
         record.getHeader().setAttribute("couchbase.collection", location.getCollection());
         return record;
      } catch (Exception var5) {
         this.errorRecordHandler.onError(new OnRecordErrorException(Errors.COUCHBASE_44, new Object[]{document, location, var5.getMessage(), var5}));
         return record;
      }
   }

   private void waitIfNeeded() {
      if (this.queryRateLimiter != null) {
         CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.WAITING_FOR_RATE_LIMIT_PERMIT);
         double waitTime = this.queryRateLimiter.acquire();
         CouchbaseGauge.updateStatusGauge(this.gaugeMap, CouchbaseGauge.Status.ACQUIRED_RATE_LIMIT_PERMIT);
         this.gaugeMap.put("Last Rate Limit Wait (sec)", waitTime);
      } else {
         LOG.debug("No query rate limiter in effect; not waiting");
      }

   }

   // $FF: synthetic method
   CouchbaseRunnable(PushSource.Context x0, int x1, CouchbaseSourceAccessor x2, CouchbaseOffsetManager x3, RateLimiter x4, int x5, Object x6) {
      this(x0, x1, x2, x3, x4, x5);
   }

   public static class Builder {
      private PushSource.Context context;
      private int threadNumber;
      private CouchbaseSourceAccessor accessor;
      private CouchbaseOffsetManager offsetManager;
      private RateLimiter queryRateLimiter;
      private int maxBatchSize;

      public Builder setContext(PushSource.Context context) {
         this.context = context;
         return this;
      }

      public Builder setThreadNumber(int threadNumber) {
         this.threadNumber = threadNumber;
         return this;
      }

      public Builder setCouchbaseAccessor(CouchbaseSourceAccessor accessor) {
         this.accessor = accessor;
         return this;
      }

      public Builder setOffsetManager(CouchbaseOffsetManager offsetManager) {
         this.offsetManager = offsetManager;
         return this;
      }

      public Builder setQueryRateLimiter(RateLimiter queryRateLimiter) {
         this.queryRateLimiter = queryRateLimiter;
         return this;
      }

      public Builder setMaxBatchSize(int maxBatchSize) {
         this.maxBatchSize = maxBatchSize;
         return this;
      }

      public CouchbaseRunnable build() {
         return new CouchbaseRunnable(this.context, this.threadNumber, this.accessor, this.offsetManager, this.queryRateLimiter, this.maxBatchSize);
      }
   }
}
