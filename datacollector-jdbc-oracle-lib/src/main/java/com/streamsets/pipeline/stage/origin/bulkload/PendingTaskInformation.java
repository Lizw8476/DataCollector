package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.impl.Utils;

public class PendingTaskInformation {
   private long numberOfPendingTasks;
   private long numberOfProcessedRecords;

   PendingTaskInformation(long numberOfTasks) {
      this.numberOfPendingTasks = numberOfTasks;
      this.numberOfProcessedRecords = 0L;
   }

   synchronized boolean decrementPendingTask(long processedRecords) {
      Utils.checkState(this.numberOfPendingTasks > 0L, "All tasks already completed");
      this.numberOfProcessedRecords = processedRecords;
      return --this.numberOfPendingTasks == 0L;
   }

   long getRecordCount() {
      return this.numberOfProcessedRecords;
   }
}
