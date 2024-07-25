package com.streamsets.datacollector.runner.production;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.SourceOffsetTracker;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductionSourceOffsetCommitterOffsetTracker implements SourceOffsetTracker {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionSourceOffsetCommitterOffsetTracker.class);
   private final OffsetCommitter offsetCommitter;
   private final File offsetFile;
   private String newOffset = "";

   public ProductionSourceOffsetCommitterOffsetTracker(String name, String revision, RuntimeInfo runtimeInfo, OffsetCommitter offsetCommitter) {
      this.offsetCommitter = offsetCommitter;
      this.offsetFile = OffsetFileUtil.getPipelineOffsetFile(runtimeInfo, name, revision);
      this.createOffsetFileIfRequired();
   }

   private void createOffsetFileIfRequired() {
      if (!this.offsetFile.exists()) {
         try {
            this.offsetFile.createNewFile();
         } catch (IOException var2) {
            throw new RuntimeException(Utils.format("Could not create file '{}'", new Object[]{this.offsetFile.getAbsolutePath()}), var2);
         }
      }

   }

   public boolean isFinished() {
      return this.newOffset == null;
   }

   public void commitOffset(String entity, String newOffset) {
      Preconditions.checkArgument("$com.streamsets.datacollector.pollsource.offset$".equals(entity), "Trying to commit offset for invalid entity: " + entity);
      this.newOffset = newOffset;

      try {
         if (LOG.isTraceEnabled()) {
            LOG.trace("Commit offset '{}'", newOffset);
         }

         this.offsetCommitter.commit(newOffset);
         if (!this.offsetFile.setLastModified(System.currentTimeMillis())) {
            LOG.warn("Failed to set Last Modified on file " + this.offsetFile);
         }

      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }
   }

   public Map getOffsets() {
      return Collections.singletonMap("$com.streamsets.datacollector.pollsource.offset$", this.newOffset);
   }

   public long getLastBatchTime() {
      return this.offsetFile.lastModified();
   }

   public void resetOffset() {
      LOG.warn("Ignored request to reset offset.");
   }
}
