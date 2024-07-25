package com.streamsets.datacollector.execution.manager.standalone;

import com.google.common.cache.Cache;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RunnerEvictionListener implements StateEventListener {
   private static final Logger LOG = LoggerFactory.getLogger(RunnerEvictionListener.class);
   private Cache runnerCache;

   public RunnerEvictionListener(Cache runnerCache) {
      this.runnerCache = runnerCache;
   }

   public void onStateChange(PipelineState fromState, PipelineState toState, String toStateJson, ThreadUsage threadUsage, Map offset) {
      if (!toState.getStatus().isActive()) {
         String cacheKey = StandaloneAndClusterPipelineManager.getNameAndRevString(toState.getPipelineId(), toState.getRev());
         BasePipelineManager.RunnerInfo runnerInfo = (BasePipelineManager.RunnerInfo)this.runnerCache.getIfPresent(cacheKey);
         if (runnerInfo != null) {
            Runner runner = runnerInfo.getRunner();
            LOG.info("Removing runner for pipeline {}", toState.getPipelineId());
            this.runnerCache.invalidate(cacheKey);
            runner.close();
         } else {
            LOG.debug("Runner is not present in cache for pipeline: {}", toState.getPipelineId());
         }
      }

   }
}
