package com.streamsets.pipeline.lib.dirspooler.client;

import com.codahale.metrics.Meter;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.offset.SpoolerOffset;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetManager;
import com.streamsets.pipeline.lib.util.AntPathMatcher;
import com.streamsets.pipeline.lib.util.FileNameUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.lang3.EnumUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpoolerClient {
   private static final Logger LOG = LoggerFactory.getLogger(SpoolerClient.class);
   private final PushSource.Context context;
   private final SpoolerConfigs spoolerConfigs;
   private AntPathMatcher antPathMatcher;
   private ArrayBlockingQueue objectQueue;
   private SpoolerOffset queueOffset;
   private final Map offsetsMap;
   private final Queue orphanThreads;
   private final AtomicBoolean noMoreDataEventSent;
   private final AtomicLong noMoreDataRecordCount;
   private final AtomicLong noMoreDataErrorCount;
   private final AtomicLong noMoreDataObjectCount;
   private final Map<String, Long> objectFinishedRecordCount;
   private final Map<String, Long> objectFinishedErrorCount;
   private volatile boolean newDataAfterEventSent;
   private Meter spoolQueueMeter;

   SpoolerClient(PushSource.Context context, SpoolerConfigs spoolerConfigs) {
      this.context = context;
      this.spoolerConfigs = spoolerConfigs;
      this.newDataAfterEventSent = true;
      this.offsetsMap = new ConcurrentHashMap();
      this.orphanThreads = new LinkedList();
      this.noMoreDataEventSent = new AtomicBoolean(false);
      this.noMoreDataRecordCount = new AtomicLong();
      this.noMoreDataErrorCount = new AtomicLong();
      this.noMoreDataObjectCount = new AtomicLong();
      this.objectFinishedRecordCount = new HashMap();
      this.objectFinishedErrorCount = new HashMap();
   }

   public void init() {
      this.objectQueue = new ArrayBlockingQueue(this.spoolerConfigs.getPoolSize());
      this.spoolQueueMeter = this.context.createMeter("spoolQueue");
      this.antPathMatcher = new AntPathMatcher(this.spoolerConfigs.getDelimiter());
   }

   public void destroy() {
      if (this.objectQueue != null) {
         this.objectQueue.clear();
         this.objectQueue = null;
      }

   }

   public synchronized void enqueueObject(SpoolerClientObject spooledObject) {
      if (spooledObject == null) {
         LOG.debug("Object was not added to the queue as it was null, ignoring it");
      } else if (spooledObject.isDirectory()) {
         LOG.debug("Object '{}' is a directory, ignoring", spooledObject.getKey());
      } else if (!this.isEligible(spooledObject)) {
         LOG.debug("Object '{}' was not suitable, ignoring it", spooledObject.getKey());
      } else if (this.objectQueue.contains(spooledObject)) {
         LOG.debug("Object '{}' is already enqueued, ignoring", spooledObject.getKey());
      } else {
         try {
            SpoolerOffset offset = new SpoolerOffset();
            offset.fromObject(spooledObject, this.spoolerConfigs.getObjectOrdering());
            if (offset.isAfter(this.queueOffset)) {
               this.queueOffset = offset;
               LOG.debug("Object '{}' with eTag '{}' and last modified timestamp {} ms added to the queue", new Object[]{spooledObject.getKey(), spooledObject.getETag(), spooledObject.getLastModified()});
               this.objectQueue.put(spooledObject);
               this.spoolQueueMeter.mark((long)this.objectQueue.size());
            }

            LOG.debug("Spooled objects enqueued for record creation: {}", this.objectQueue.size());
         } catch (InterruptedException var3) {
            throw new StageException(Errors.SPOOLDIR_111, new Object[]{spooledObject.getKey(), var3});
         }
      }

   }

   public SpoolerClientObject poolForObject(long wait, TimeUnit timeUnit, BatchContext batchContext) {
      SpoolerClientObject next = null;

      try {
         next = (SpoolerClientObject)this.context.localIdleCall(() -> {
            return (SpoolerClientObject)this.objectQueue.poll(wait, timeUnit);
         }, Objects::isNull, "Polling for object, waiting up to '{}'ms", new Object[]{TimeUnit.MILLISECONDS.convert(wait, timeUnit)});
         if (!this.newDataAfterEventSent) {
            this.restartNoMoreDataEvent();
            this.newDataAfterEventSent = true;
         }

         if (next == null && this.objectQueue.isEmpty() && this.newDataAfterEventSent) {
            this.newDataAfterEventSent = !this.sendNoMoreDataEvent(batchContext);
         }
      } finally {
         LOG.debug("Polling for object returned '{}'", next == null ? null : next.getKey());
         LOG.debug("Objects in queue: {}", this.objectQueue.size());
      }

      return next;
   }

   public ObjectOrdering getObjectOrdering() {
      return this.spoolerConfigs.getObjectOrdering();
   }

   public void initOffset(Map lastSourceOffset) {
      int lastSourceOffsetSize = lastSourceOffset.size();
      List<OffsetManager> offsetList = new ArrayList();
      Iterator var4 = lastSourceOffset.values().iterator();

      OffsetManager offsetManager;
      while(var4.hasNext()) {
         String offsetString = (String)var4.next();
         offsetManager = new OffsetManager(SpoolerOffset.class, SpoolerClientSource.class, new HashMap());
         offsetManager.deserialize(offsetString);
         if (((SpoolerOffset)offsetManager.getCurrentOffsetEntity()).isValid() && this.antPathMatcher.match(this.spoolerConfigs.getPrefixPattern(), ((SpoolerOffset)offsetManager.getCurrentOffsetEntity()).getKey())) {
            offsetList.add(offsetManager);
         }
      }

      offsetList.sort(Comparator.comparing(OffsetManager::getCurrentOffsetEntity, new Comparator<Offset>() {
         @Override
         public int compare(Offset o1, Offset o2) {
            return ((SpoolerOffset)o1).compareTo((SpoolerOffset)o2);
         }
      }));
      int threadCount = 0;

      for(Iterator var9 = offsetList.iterator(); var9.hasNext(); ++threadCount) {
         offsetManager = (OffsetManager)var9.next();
         if (threadCount < this.spoolerConfigs.getNumberOfThreads()) {
            this.offsetsMap.put(threadCount, offsetManager);
            this.context.commitOffset(String.valueOf(threadCount), offsetManager.serialize());
         } else {
            this.orphanThreads.add(offsetManager);
         }
      }

      int i;
      for(i = this.offsetsMap.size(); i < this.spoolerConfigs.getNumberOfThreads(); ++i) {
         SpoolerOffset newOffset = new SpoolerOffset();
         newOffset.setOrdering(this.spoolerConfigs.getObjectOrdering());
         offsetManager = new OffsetManager(SpoolerOffset.class, SpoolerClientSource.class, new HashMap());
         ((SpoolerOffset)offsetManager.getCurrentOffsetEntity()).fromOffset(newOffset);
         this.offsetsMap.put(i, offsetManager);
         this.context.commitOffset(String.valueOf(i), offsetManager.serialize());
      }

      for(i = this.offsetsMap.size(); i < lastSourceOffsetSize; ++i) {
         this.context.commitOffset(String.valueOf(i), null);
      }

      this.queueOffset = new SpoolerOffset();
      if (!offsetList.isEmpty()) {
         this.queueOffset = (SpoolerOffset)((OffsetManager)offsetList.get(offsetList.size() - 1)).getCurrentOffsetEntity();
      } else {
         this.queueOffset.setOrdering(this.spoolerConfigs.getObjectOrdering());
      }

   }

   public SpoolerOffset getOffset(int runnerId) {
      OffsetManager offsetManager = (OffsetManager)this.offsetsMap.get(runnerId);
      if (((SpoolerOffset)offsetManager.getCurrentOffsetEntity()).isProcessed() && !this.orphanThreads.isEmpty()) {
         offsetManager = (OffsetManager)this.orphanThreads.poll();
         this.offsetsMap.put(runnerId, offsetManager);
         this.context.commitOffset(String.valueOf(runnerId), offsetManager.serialize());
      }

      return (SpoolerOffset)offsetManager.getCurrentOffsetEntity();
   }

   public void updateOffset(int runnerId, SpoolerOffset offset) {
      OffsetManager offsetManager = (OffsetManager)this.offsetsMap.get(runnerId);
      ((SpoolerOffset)offsetManager.getCurrentOffsetEntity()).fromOffset(offset);
      this.context.commitOffset(String.valueOf(runnerId), offsetManager.serialize());
   }

   public SpoolerOffset getQueueOffset() {
      return this.queueOffset;
   }

   public long incrementNoMoreDataRecordCount() {
      return this.noMoreDataRecordCount.incrementAndGet();
   }

   public long incrementNoMoreDataErrorCount() {
      return this.noMoreDataErrorCount.incrementAndGet();
   }

   public long incrementNoMoreDataObjectCount() {
      return this.noMoreDataObjectCount.incrementAndGet();
   }

   public boolean sendNoMoreDataEvent(BatchContext batchContext) {
      boolean eventSent = false;
      if (this.allObjectsProcessed() && !this.noMoreDataEventSent.getAndSet(true)) {
         NoMoreDataEvent.EVENT_CREATOR.create(this.context, batchContext).with("record-count", this.noMoreDataRecordCount.get()).with("error-count", this.noMoreDataErrorCount.get()).with("file-count", this.noMoreDataObjectCount.get()).createAndSend();
         this.noMoreDataRecordCount.set(0L);
         this.noMoreDataErrorCount.set(0L);
         this.noMoreDataObjectCount.set(0L);
         eventSent = true;
      }

      return eventSent;
   }

   private boolean allObjectsProcessed() {
      Iterator var1 = this.offsetsMap.values().iterator();

      OffsetManager offset;
      do {
         if (!var1.hasNext()) {
            return true;
         }

         offset = (OffsetManager)var1.next();
      } while(!((SpoolerOffset)offset.getCurrentOffsetEntity()).isValid() || ((SpoolerOffset)offset.getCurrentOffsetEntity()).isProcessed());

      return false;
   }

   public void restartNoMoreDataEvent() {
      this.noMoreDataEventSent.set(false);
   }

   public long incrementObjectProcessedRecordCounter(String objectName) {
      return (Long)this.objectFinishedRecordCount.merge(objectName, 1L, Long::sum);
   }

   public long incrementObjectProcessedErrorCounter(String objectName) {
      return (Long)this.objectFinishedErrorCount.merge(objectName, 1L, Long::sum);
   }

   public void sendNewObjectEvent(String objectName, BatchContext batchContext) {
      NewFileEvent.EVENT_CREATOR.create(this.context, batchContext).with("filepath", objectName).createAndSend();
   }

   public void sendObjectFinishedEvent(String objectName, BatchContext batchContext) {
      long records = this.objectFinishedRecordCount.containsKey(objectName) ? (Long)this.objectFinishedRecordCount.get(objectName) : 0L;
      long errors = this.objectFinishedErrorCount.containsKey(objectName) ? (Long)this.objectFinishedErrorCount.get(objectName) : 0L;
      FinishedFileEvent.EVENT_CREATOR.create(this.context, batchContext).with("filepath", objectName).with("record-count", records).with("error-count", errors).createAndSend();
      this.removeObjectCounters(objectName);
   }

   private void removeObjectCounters(String objectName) {
      this.objectFinishedRecordCount.remove(objectName);
      this.objectFinishedErrorCount.remove(objectName);
   }

   public void sendLineageEvent(SpoolerClientObject spoolerObject) {
      if (EnumUtils.isValidEnum(EndPointType.class, this.spoolerConfigs.getProvider())) {
         LineageEvent event = this.context.createLineageEvent(LineageEventType.ENTITY_READ);
         event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, this.spoolerConfigs.getProvider());
         event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, spoolerObject.getKey());
         event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.spoolerConfigs.getLocation());
         Map props = new HashMap();
         props.put(LineageEventKeyType.ASSET.getLabel(), FileNameUtil.getExtension(spoolerObject.getKey()));
         props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
         props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
         props.put(LineageEventKeyType.LEVEL_3.getLabel(), FileNameUtil.getBaseName(spoolerObject.getKey()));
         event.setProperties(props);
         this.context.publishLineageEvent(event);
      }

   }

   public boolean isEligible(SpoolerClientObject object) {
      if (object != null && object.getKey() != null) {
         LOG.debug("Checking object with key '{}' eligibility...", object.getKey());
         if (!this.antPathMatcher.match(this.spoolerConfigs.getPrefixPattern(), object.getKey().substring(this.spoolerConfigs.getCommonPrefix().length()))) {
            LOG.debug("Prefix pattern '{}' did not match current object key '{}'", this.spoolerConfigs.getPrefixPattern(), object.getKey());
            return false;
         } else {
            SpoolerOffset current = this.getQueueOffset();
            if (current != null && current.isValid()) {
               SpoolerOffset objectOffset = new SpoolerOffset();
               objectOffset.fromObject(object, this.spoolerConfigs.getObjectOrdering());
               boolean isAfter = objectOffset.isAfter(current);
               if (isAfter) {
                  LOG.debug("Offset for object with key '{}', timestamp '{}', eTag '{}' and processed offset '{}' is before object with key '{}', timestamp '{}' and eTag '{}', object is suitable", new Object[]{current.getKey(), current.getLastModifiedTimestamp(), current.getETag(), current.getParserOffset(), object.getKey(), object.getLastModified().toInstant().toEpochMilli(), object.getETag()});
               } else {
                  LOG.debug("Offset for object with key '{}', timestamp '{}', eTag '{}' and processed offset '{}' is after object with key '{}', timestamp '{}' and eTag '{}', object is not suitable", new Object[]{current.getKey(), current.getLastModifiedTimestamp(), current.getETag(), current.getParserOffset(), object.getKey(), object.getLastModified().toInstant().toEpochMilli(), object.getETag()});
               }

               return isAfter;
            } else {
               LOG.debug("No offset available, object with key '{}' is suitable", object.getKey());
               return true;
            }
         }
      } else {
         LOG.debug("Object is null");
         return false;
      }
   }
}
