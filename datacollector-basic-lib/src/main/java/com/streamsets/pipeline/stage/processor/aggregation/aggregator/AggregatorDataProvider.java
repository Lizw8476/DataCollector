package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.EvictingQueue;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.processor.aggregation.WindowType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class AggregatorDataProvider {
   private final WindowType windowType;
   private final Set aggregators;
   private volatile Map data;
   private EvictingQueue dataWindowQueue;
   private volatile List dataWindowList;
   private DataWindow currentDataWindow;
   private boolean started;
   private boolean stopped;

   public AggregatorDataProvider(int windowsToKeep, WindowType windowType) {
      Utils.checkArgument(windowsToKeep > 0, "windows to keep must be greater than zero");
      this.aggregators = new HashSet();
      this.dataWindowQueue = EvictingQueue.create(windowsToKeep);
      this.dataWindowList = Collections.emptyList();
      this.windowType = windowType;
   }

   @VisibleForTesting
   DataWindow createDataWindow(long endTimeMillis) {
      return new DataWindow(endTimeMillis);
   }

   public void addAggregator(Aggregator aggregator) {
      Utils.checkState(!this.started, "Already started");
      this.aggregators.add(aggregator);
   }

   public void start(long newDataWindowEndTimeMillis) {
      this.started = true;
      this.roll(newDataWindowEndTimeMillis);
   }

   public Map stop() {
      Utils.checkState(this.started, "Not started");
      Utils.checkState(!this.stopped, "Already stopped");
      this.stopped = true;
      long currentTimeMillis = System.currentTimeMillis();
      Iterator var3 = this.data.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry e = (Map.Entry)var3.next();
         ((AggregatorData)e.getValue()).setTime(currentTimeMillis);
      }

      Map result = this.data;
      result = this.aggregateDataWindows(result);
      return result;
   }

   public Map roll(long newDataWindowEndTimeMillis) {
      Utils.checkState(this.started, "Not started");
      Utils.checkState(!this.stopped, "Already stopped");
      Map result = this.data;
      Map newData = new ConcurrentHashMap();
      Iterator var5 = this.aggregators.iterator();

      while(var5.hasNext()) {
         Aggregator aggregator = (Aggregator)var5.next();
         newData.put(aggregator, aggregator.createAggregatorData(newDataWindowEndTimeMillis));
      }

      this.data = newData;
      Map oldData = result;
      result = this.aggregateDataWindows(result);
      if (this.currentDataWindow != null) {
         this.currentDataWindow.setDataAndClose(oldData);
      }

      DataWindow newDataWindow = this.createDataWindow(newDataWindowEndTimeMillis);
      synchronized(this.dataWindowQueue) {
         this.dataWindowQueue.add(newDataWindow);
         this.dataWindowList = new ArrayList(this.dataWindowQueue);
      }

      this.currentDataWindow = newDataWindow;
      return result;
   }

   public Map get() {
      Utils.checkState(this.started, "Not started");
      return this.data;
   }

   public List getDataWindows() {
      return this.dataWindowList;
   }

   public AggregatorData getData(Aggregator aggregator) {
      Utils.checkState(this.started, "Not started");
      Utils.checkState(!this.stopped, "Already stopped");
      Utils.checkNotNull(aggregator, "aggregator");
      Utils.checkArgument(this.aggregators.contains(aggregator), Utils.formatL("Aggregator {} is not registered to provider", new Object[]{aggregator}));
      return (AggregatorData)this.data.get(aggregator);
   }

   private Map aggregateDataWindows(Map result) {
      int windowSize = this.dataWindowList.size();
      if (WindowType.SLIDING == this.windowType && windowSize > 0) {
         result = new HashMap();
         List oldDataWindowList = new ArrayList(this.dataWindowList);
         Iterator var4 = this.aggregators.iterator();

         while(var4.hasNext()) {
            Aggregator aggregator = (Aggregator)var4.next();
            AggregatorData aggregatorData = aggregator.createAggregatorData(((DataWindow)oldDataWindowList.get(windowSize - 1)).getEndTimeMillis());
            Iterator var7 = oldDataWindowList.iterator();

            while(var7.hasNext()) {
               DataWindow dataWindow = (DataWindow)var7.next();
               aggregatorData.aggregate(dataWindow.getData(aggregator).getAggregatable());
            }

            ((Map)result).put(aggregator, aggregatorData);
         }
      }

      return (Map)result;
   }

   class DataWindow {
      private final long endTimeMillis;
      private volatile Map data;

      private DataWindow(long endTimeMillis) {
         this.endTimeMillis = endTimeMillis;
      }

      long getEndTimeMillis() {
         return this.endTimeMillis;
      }

      AggregatorData getData(Aggregator aggregator) {
         return this.data != null ? (AggregatorData)this.data.get(aggregator) : (AggregatorData)AggregatorDataProvider.this.get().get(aggregator);
      }

      @VisibleForTesting
      void setDataAndClose(Map data) {
         this.data = data;
      }

      boolean isClosed() {
         return this.data != null;
      }

      // $FF: synthetic method
      DataWindow(long x1, Object x2) {
         this(x1);
      }
   }
}
