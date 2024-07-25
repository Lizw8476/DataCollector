package com.streamsets.pipeline.stage.executor.s3.config;

import com.streamsets.pipeline.api.Label;

public enum TaskType implements Label {
   CREATE_NEW_OBJECT("Create New Object"),
   COPY_OBJECT("Copy Object"),
   CHANGE_EXISTING_OBJECT("Add Tags to Existing Object");

   private String label;

   private TaskType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TaskType[] $values() {
      return new TaskType[]{CREATE_NEW_OBJECT, COPY_OBJECT, CHANGE_EXISTING_OBJECT};
   }
}
