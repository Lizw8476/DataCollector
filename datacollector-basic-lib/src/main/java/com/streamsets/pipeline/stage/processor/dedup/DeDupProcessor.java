package com.streamsets.pipeline.stage.processor.dedup;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.RecordProcessor;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.hashing.HashingUtil.HashType;
import com.streamsets.pipeline.lib.queue.XEvictingQueue;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DeDupProcessor extends RecordProcessor {
   private static final String CACHE_KEY = "cache";
   private static final Logger LOG = LoggerFactory.getLogger(DeDupProcessor.class);
   private final int recordCountWindow;
   private final int timeWindowSecs;
   private final SelectFields compareFields;
   private final List fieldsToCompare;
   private CacheCleaner cacheCleaner;
   private static final Object VOID = new Object();
   private HashFunction hasher;
   private HashingUtil.RecordFunnel funnel;
   private Cache hashCache;
   private XEvictingQueue hashBuffer;
   private String uniqueLane;
   private String duplicateLane;
   private String hashAttrName;

   public DeDupProcessor(int recordCountWindow, int timeWindowSecs, SelectFields compareFields, List fieldsToCompare) {
      this.recordCountWindow = recordCountWindow;
      this.timeWindowSecs = timeWindowSecs;
      this.compareFields = compareFields;
      this.fieldsToCompare = fieldsToCompare;
   }

   protected List init() {
      List issues = super.init();
      if (this.recordCountWindow <= 0) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.DE_DUP.name(), "recordCountWindow", Errors.DEDUP_00, new Object[]{this.recordCountWindow}));
      }

      if (this.timeWindowSecs < 0) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.DE_DUP.name(), "timeWindowSecs", Errors.DEDUP_01, new Object[]{this.timeWindowSecs}));
      }

      if (this.compareFields == SelectFields.SPECIFIED_FIELDS && this.fieldsToCompare.isEmpty()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.DE_DUP.name(), "compareFields", Errors.DEDUP_02, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.hasher = HashingUtil.getHasher(HashType.MURMUR3_128);
         this.funnel = this.compareFields == SelectFields.ALL_FIELDS ? HashingUtil.getRecordFunnel(Collections.EMPTY_LIST, false, true, '\u0000') : HashingUtil.getRecordFunnel(this.fieldsToCompare, false, true, '\u0000');
         Map runnerSharedMap = ((Processor.Context)this.getContext()).getStageRunnerSharedMap();
         synchronized(runnerSharedMap) {
            if (!runnerSharedMap.containsKey("cache")) {
               CacheBuilder cacheBuilder = CacheBuilder.newBuilder();
               if (this.timeWindowSecs > 0) {
                  cacheBuilder.expireAfterWrite((long)this.timeWindowSecs, TimeUnit.SECONDS);
               }

               if (LOG.isDebugEnabled()) {
                  cacheBuilder.recordStats();
               }

               this.hashCache = cacheBuilder.build();
               runnerSharedMap.put("cache", this.hashCache);
            } else {
               this.hashCache = (Cache)runnerSharedMap.get("cache");
            }
         }

         this.cacheCleaner = new CacheCleaner(this.hashCache, "DeDupProcessor", 600000L);
         this.hashBuffer = XEvictingQueue.create(this.recordCountWindow);
         this.hashAttrName = this.getInfo() + ".hash";
         this.uniqueLane = (String)((Processor.Context)this.getContext()).getOutputLanes().get(OutputStreams.UNIQUE.ordinal());
         this.duplicateLane = (String)((Processor.Context)this.getContext()).getOutputLanes().get(OutputStreams.DUPLICATE.ordinal());
      }

      return issues;
   }

   boolean duplicateCheck(Record record) throws ExecutionException {
      HashCode hash = this.hasher.hashObject(record, this.funnel);
      record.getHeader().setAttribute(this.hashAttrName, hash.toString());
      HashCode hashInstance = (HashCode)this.hashCache.get(hash, () -> {
         return hash;
      });
      boolean dup = hashInstance != hash;
      if (!dup) {
         HashCode evicted = (HashCode)this.hashBuffer.addAndGetEvicted(hash);
         if (evicted != null) {
            this.hashCache.invalidate(evicted);
         }
      }

      return dup;
   }

   public void process(Batch batch, BatchMaker batchMaker) throws StageException {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      }

      super.process(batch, batchMaker);
   }

   protected void process(Record record, BatchMaker batchMaker) throws StageException {
      try {
         if (this.duplicateCheck(record)) {
            batchMaker.addRecord(record, new String[]{this.duplicateLane});
         } else {
            batchMaker.addRecord(record, new String[]{this.uniqueLane});
         }

      } catch (ExecutionException | IllegalArgumentException var4) {
         LOG.error("Error processing Record", var4);
         throw new OnRecordErrorException(Errors.DEDUP_04, new Object[]{var4.toString()});
      }
   }
}
