package com.streamsets.datacollector.runner.production;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.SourceOffsetTracker;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductionSourceOffsetTracker implements SourceOffsetTracker {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionSourceOffsetTracker.class);
   private Map offsets;
   private volatile long lastBatchTime;
   private boolean finished;
   private final String pipelineName;
   private final String rev;
   private final RuntimeInfo runtimeInfo;

   @Inject
   public ProductionSourceOffsetTracker(@Named("name") String pipelineName, @Named("rev") String rev, RuntimeInfo runtimeInfo) {
      this.pipelineName = pipelineName;
      this.rev = rev;
      this.runtimeInfo = runtimeInfo;
      this.offsets = new HashMap(this.getSourceOffset(pipelineName, rev));
   }

   public boolean isFinished() {
      return this.finished;
   }

   public void commitOffset(String entity, String newOffset) {
      this.lastBatchTime = System.currentTimeMillis();
      if (entity != null) {
         if ("$com.streamsets.datacollector.pollsource.offset$".equals(entity)) {
            this.finished = newOffset == null;
         }

         synchronized(this.offsets) {
            if (newOffset == null) {
               this.offsets.remove(entity);
            } else {
               this.offsets.put(entity, newOffset);
            }

            this.saveOffset(this.pipelineName, this.rev, this.offsets);
         }
      }
   }

   public Map getOffsets() {
      return Collections.unmodifiableMap(this.offsets);
   }

   public Map getSourceOffset(String pipelineName, String rev) {
      return OffsetFileUtil.saveIfEmpty(this.runtimeInfo, pipelineName, rev);
   }

   public void resetOffset() {
      OffsetFileUtil.resetOffsets(this.runtimeInfo, this.pipelineName, this.rev);
   }

   private void saveOffset(String pipelineName, String rev, Map offset) {
      OffsetFileUtil.saveOffsets(this.runtimeInfo, pipelineName, rev, offset);
   }

   public long getLastBatchTime() {
      return this.lastBatchTime;
   }
}
