package com.streamsets.dc.execution.manager.standalone;

import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.util.Configuration;
import java.util.Map;
import javax.inject.Inject;

public class ResourceManager implements StateEventListener {
   private int currentCapacity;

   @Inject
   public ResourceManager(Configuration configuration) {
      this.currentCapacity = configuration.get("runner.thread.pool.size", 50) * 10;
   }

   public boolean requestRunnerResources(ThreadUsage threadUsage) {
      synchronized(this) {
         int newCapacity = threadUsage.reserve(this.currentCapacity);
         if (newCapacity < 0) {
            return false;
         } else {
            this.currentCapacity = newCapacity;
            return true;
         }
      }
   }

   public void onStateChange(PipelineState fromState, PipelineState toState, String toStateJson, ThreadUsage threadUsage, Map offset) {
      if (fromState.getStatus().isActive() && !toState.getStatus().isActive() || toState.getStatus() == PipelineStatus.RETRY) {
         synchronized(this) {
            this.currentCapacity = threadUsage.release(this.currentCapacity);
         }
      }

   }
}
