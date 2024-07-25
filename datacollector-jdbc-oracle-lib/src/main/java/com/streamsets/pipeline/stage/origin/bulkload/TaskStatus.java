package com.streamsets.pipeline.stage.origin.bulkload;

public enum TaskStatus {
   NOT_STARTED("Not started"),
   RUNNING("Running"),
   DONE("Done"),
   FAILED("Failed");

   private final String msg;

   private TaskStatus(String msg) {
      this.msg = msg;
   }

   // $FF: synthetic method
   private static TaskStatus[] $values() {
      return new TaskStatus[]{NOT_STARTED, RUNNING, DONE, FAILED};
   }
}
