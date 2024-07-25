package com.streamsets.pipeline.stage.cloudstorage.executor.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TaskType implements Label {
   CREATE_OBJECT("Create New Object"),
   COPY_OBJECT("Copy Object"),
   MOVE_OBJECT("Move Object"),
   CHANGE_OBJECT("Set Object Metadata");

   private String label;

   private TaskType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TaskType[] $values() {
      return new TaskType[]{CREATE_OBJECT, COPY_OBJECT, MOVE_OBJECT, CHANGE_OBJECT};
   }
}
