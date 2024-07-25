package com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean;

import java.util.Optional;

public class TaskState {
   private Optional statusRecord = Optional.empty();
   private Optional timeoutRecord = Optional.empty();

   public Optional getStatusRecord() {
      return this.statusRecord;
   }

   public TaskState setStatusRecord(StatusRecord statusRecord) {
      this.statusRecord = Optional.ofNullable(statusRecord);
      this.timeoutRecord = Optional.empty();
      return this;
   }

   public Optional getTimeoutRecord() {
      return this.timeoutRecord;
   }

   public TaskState setTimeoutRecord(TimeoutRecord timeoutRecord) {
      this.timeoutRecord = Optional.ofNullable(timeoutRecord);
      this.statusRecord = Optional.empty();
      return this;
   }

   public void clear() {
      this.statusRecord = Optional.empty();
      this.timeoutRecord = Optional.empty();
   }
}
