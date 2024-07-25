package com.streamsets.datacollector.runner.preview;

import com.streamsets.datacollector.runner.SourceOffsetTracker;
import java.util.HashMap;
import java.util.Map;

public class PreviewSourceOffsetTracker implements SourceOffsetTracker {
   private Map offsets;
   private boolean finished;

   public PreviewSourceOffsetTracker(Map offset) {
      this.offsets = new HashMap(offset);
      this.finished = false;
   }

   public boolean isFinished() {
      return this.finished;
   }

   public void commitOffset(String entity, String newOffset) {
      if (entity != null) {
         if ("$com.streamsets.datacollector.pollsource.offset$".equals(entity)) {
            this.finished = newOffset == null;
         }

         if (newOffset == null) {
            this.offsets.remove(entity);
         } else {
            this.offsets.put(entity, newOffset);
         }

      }
   }

   public Map getOffsets() {
      return this.offsets;
   }

   public long getLastBatchTime() {
      return 0L;
   }

   public void resetOffset() {
   }
}
