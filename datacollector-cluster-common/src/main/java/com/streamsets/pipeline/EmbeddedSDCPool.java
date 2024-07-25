package com.streamsets.pipeline;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.api.impl.Utils;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmbeddedSDCPool {
   private static final Logger LOG = LoggerFactory.getLogger(EmbeddedSDCPool.class);
   private static final boolean IS_TRACE_ENABLED;
   private final Properties properties;
   private boolean infinitePoolSize;
   private volatile boolean open = true;
   private static final ReentrantLock lock;
   private static EmbeddedSDCPool instance;
   private Set notStarted = new HashSet();
   private Map batchRead = new HashMap();
   private Set used = new HashSet();
   private int sparkProcessorCount;

   protected EmbeddedSDCPool(Properties properties) throws Exception {
      this.properties = properties;
      this.infinitePoolSize = Boolean.valueOf(properties.getProperty("sdc.pool.size.infinite", "true"));
   }

   public static EmbeddedSDCPool createPool(Properties properties) throws Exception {
      lock.lock();

      EmbeddedSDCPool var1;
      try {
         Preconditions.checkArgument(instance == null, "EmbeddedSDCPool has already been created.");
         instance = new EmbeddedSDCPool(properties);
         var1 = instance;
      } finally {
         lock.unlock();
      }

      return var1;
   }

   public static EmbeddedSDCPool getPool() {
      lock.lock();

      EmbeddedSDCPool var0;
      try {
         Preconditions.checkArgument(instance != null, "EmbeddedSDCPool has not been initialized yet");
         var0 = instance;
      } finally {
         lock.unlock();
      }

      return var0;
   }

   public void setSparkProcessorCount(int count) {
      this.sparkProcessorCount = count;
   }

   protected EmbeddedSDC create() throws Exception {
      Utils.checkState(this.open, "Not open");
      EmbeddedSDC embeddedSDC = new EmbeddedSDC();
      Object pipelineStartResult = BootstrapCluster.startPipeline(() -> {
         LOG.debug("Batch completed");
      });
      Object source = pipelineStartResult.getClass().getDeclaredField("source").get(pipelineStartResult);
      if (source instanceof DSource) {
         long startTime = System.currentTimeMillis();
         long diff = 0L;

         long endTime;
         Source actualSource;
         for(actualSource = ((DSource)source).getSource(); actualSource == null && diff < 60000L; diff = endTime - startTime) {
            Thread.sleep(100L);
            actualSource = ((DSource)source).getSource();
            endTime = System.currentTimeMillis();
         }

         if (actualSource == null) {
            throw new IllegalStateException("Actual source is null, pipeline may not have been initialized");
         }

         source = actualSource;
      }

      if (!(source instanceof ClusterSource)) {
         throw new IllegalArgumentException("Source is not of type ClusterSource: " + source.getClass().getName());
      } else {
         embeddedSDC.setSource((ClusterSource)source);
         embeddedSDC.setSparkProcessors((List)pipelineStartResult.getClass().getDeclaredField("sparkProcessors").get(pipelineStartResult));
         return embeddedSDC;
      }
   }

   public synchronized EmbeddedSDC getNotStartedSDC() throws Exception {
      if (IS_TRACE_ENABLED) {
         LOG.trace("Getting SDC whose pipeline has not started.");
      }

      Iterator notStartedIter = this.notStarted.iterator();
      EmbeddedSDC sdc;
      if (notStartedIter.hasNext()) {
         sdc = (EmbeddedSDC)notStartedIter.next();
         notStartedIter.remove();
      } else {
         sdc = this.create();
      }

      this.used.add(sdc);
      return sdc;
   }

   public synchronized EmbeddedSDC getSDCBatchRead(int id) throws Exception {
      if (IS_TRACE_ENABLED) {
         LOG.trace("Getting SDC whose batch been read for id: " + id);
      }

      return this.getOrCreate(id, this.batchRead);
   }

   public synchronized void checkInAfterReadingBatch(int id, EmbeddedSDC sdc) throws Exception {
      if (IS_TRACE_ENABLED) {
         LOG.trace("Checking SDC in after batch written for id: " + id);
      }

      if (id == this.sparkProcessorCount) {
         sdc.getSource().completeBatch();
         this.notStarted.add(sdc);
         this.used.remove(sdc);
      } else {
         this.checkInAtId(id, sdc, this.batchRead);
      }

   }

   private EmbeddedSDC fastForward(int id) throws Exception {
      if (id == this.sparkProcessorCount) {
         return null;
      } else {
         LOG.info("No SDC was found at ID: " + id + ". Fast-forwarding..");
         EmbeddedSDC sdc;
         if (this.notStarted.isEmpty()) {
            sdc = this.create();
         } else {
            sdc = this.getNotStartedSDC();
         }

         Class clusterFunctionClass = Class.forName("com.streamsets.pipeline.cluster.ClusterFunctionImpl");
         Method getBatch = clusterFunctionClass.getMethod("getNextBatch", Integer.TYPE, EmbeddedSDC.class);
         Method forward = clusterFunctionClass.getMethod("doForward", Iterator.class, Integer.TYPE, EmbeddedSDC.class);
         sdc.getSource().put(Collections.emptyList());
         getBatch.invoke(null, 0, sdc);

         for(int i = 0; i <= id - 1; ++i) {
            forward.invoke(null, Collections.emptyIterator(), i, sdc);
         }

         return sdc;
      }
   }

   private synchronized void checkInAtId(int id, EmbeddedSDC sdc, Map sdcMap) throws Exception {
      Deque sdcList = (Deque)sdcMap.computeIfAbsent(id, (i) -> {
         return new ArrayDeque();
      });
      sdcList.addLast(sdc);
      this.used.remove(sdc);
   }

   private EmbeddedSDC getOrCreate(int id, Map sdcMap) throws Exception {
      Deque deque = (Deque)sdcMap.computeIfAbsent(id, (key) -> {
         return new ArrayDeque();
      });
      EmbeddedSDC sdc;
      if (!deque.isEmpty()) {
         sdc = (EmbeddedSDC)deque.removeFirst();
      } else {
         sdc = this.fastForward(id);
      }

      this.used.add(sdc);
      return sdc;
   }

   public synchronized void shutdown() {
      this.open = false;
      this.used.forEach((sdc) -> {
         sdc.getSource().shutdown();
      });
      this.shutdownAllInMap(this.batchRead);
      this.notStarted.forEach((sdc) -> {
         sdc.getSource().shutdown();
      });
   }

   private void shutdownAllInMap(Map sdcMap) {
      sdcMap.values().forEach((sdcList) -> {
         sdcList.forEach((sdc) -> {
            sdc.getSource().shutdown();
         });
      });
   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
      lock = new ReentrantLock();
   }
}
