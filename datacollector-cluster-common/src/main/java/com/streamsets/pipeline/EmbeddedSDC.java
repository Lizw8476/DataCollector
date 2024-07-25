package com.streamsets.pipeline;

import com.streamsets.pipeline.api.impl.ClusterSource;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class EmbeddedSDC {
   private static final AtomicInteger instanceIdCounter = new AtomicInteger(0);
   private final int instanceId;
   private ClusterSource source;
   private List sparkProcessors;

   public EmbeddedSDC() {
      this.instanceId = instanceIdCounter.getAndIncrement();
   }

   public int getInstanceId() {
      return this.instanceId;
   }

   public ClusterSource getSource() {
      return this.source;
   }

   public void setSource(ClusterSource source) {
      this.source = source;
   }

   public void setSparkProcessors(List processors) {
      this.sparkProcessors = processors;
   }

   public Object getSparkProcessorAt(int id) {
      return id < this.sparkProcessors.size() ? this.sparkProcessors.get(id) : null;
   }

   public boolean inErrorState() {
      return this.source != null && this.source.inErrorState();
   }
}
