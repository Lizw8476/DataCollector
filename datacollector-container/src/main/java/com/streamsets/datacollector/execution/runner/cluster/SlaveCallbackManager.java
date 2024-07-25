package com.streamsets.datacollector.execution.runner.cluster;

import com.google.common.base.Strings;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SlaveCallbackManager {
   private static final Logger LOG = LoggerFactory.getLogger(SlaveCallbackManager.class);
   private final Map callbackTypeToCacheLock;
   private final Map slaveCallbackList;
   private String clusterToken;

   public SlaveCallbackManager() {
      this.callbackTypeToCacheLock = ImmutableMap.of(CallbackObjectType.METRICS, new ReentrantLock(), CallbackObjectType.ERROR, new ReentrantLock());
      Cache slaveMetricsCache = CacheBuilder.newBuilder().expireAfterWrite(1L, TimeUnit.MINUTES).build();
      Cache slaveerrorCache = CacheBuilder.newBuilder().build();
      this.slaveCallbackList = ImmutableMap.of(CallbackObjectType.METRICS, slaveMetricsCache, CallbackObjectType.ERROR, slaveerrorCache);
   }

   private ReentrantLock getLock(CallbackObjectType callbackObjectType) {
      ReentrantLock reentrantLock = (ReentrantLock)this.callbackTypeToCacheLock.get(callbackObjectType);
      Utils.checkNotNull(reentrantLock, "Invalid callbackTypeToCacheLock list initialization");
      return reentrantLock;
   }

   private Cache getCache(CallbackObjectType callbackObjectType) {
      Cache slaveCallbackCache = (Cache)this.slaveCallbackList.get(callbackObjectType);
      Utils.checkNotNull(slaveCallbackCache, "Invalid SlaveCallBack list initialization");
      return slaveCallbackCache;
   }

   public Collection getSlaveCallbackList(CallbackObjectType callbackObjectType) {
      ReentrantLock lock = this.getLock(callbackObjectType);
      lock.lock();

      ArrayList callbackInfoSet;
      try {
         callbackInfoSet = new ArrayList(this.getCache(callbackObjectType).asMap().values());
      } finally {
         lock.unlock();
      }

      return callbackInfoSet;
   }

   public Map updateSlaveCallbackInfo(CallbackInfo callbackInfo) {
      String sdcToken = Strings.nullToEmpty(this.clusterToken);
      if (sdcToken.equals(callbackInfo.getSdcClusterToken()) && !"UNDEF".equals(callbackInfo.getSdcURL())) {
         ReentrantLock lock = this.getLock(callbackInfo.getCallbackObjectType());
         lock.lock();

         try {
            this.getCache(callbackInfo.getCallbackObjectType()).put(callbackInfo.getSdcURL(), callbackInfo);
         } finally {
            lock.unlock();
         }
      } else {
         LOG.warn("SDC Cluster token not matched");
      }

      return null;
   }

   public void clearSlaveList() {
      List slaveCallbackObjectTypes = ImmutableList.of(CallbackObjectType.METRICS, CallbackObjectType.ERROR);
      Iterator var2 = slaveCallbackObjectTypes.iterator();

      while(var2.hasNext()) {
         CallbackObjectType callbackObjectType = (CallbackObjectType)var2.next();
         ReentrantLock lock = this.getLock(callbackObjectType);
         lock.lock();

         try {
            this.getCache(callbackObjectType).invalidateAll();
         } finally {
            lock.unlock();
         }
      }

   }

   public void clearSlaveList(CallbackObjectType callbackObjectType) {
      ReentrantLock lock = this.getLock(callbackObjectType);
      lock.lock();

      try {
         this.getCache(callbackObjectType).invalidateAll();
      } finally {
         lock.unlock();
      }

   }

   public void setClusterToken(String clusterToken) {
      this.clusterToken = clusterToken;
   }

   public String getClusterToken() {
      return this.clusterToken;
   }
}
