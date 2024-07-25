package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.lib.event.EventCreator;

public enum TaskType implements Label {
   CREATE_EMPTY_FILE("Create Empty File", HdfsMetadataExecutorEvents.FILE_CREATED),
   CHANGE_EXISTING_FILE("Change Metadata on Existing File", HdfsMetadataExecutorEvents.FILE_CHANGED),
   REMOVE_FILE("Remove File or Directory", HdfsMetadataExecutorEvents.FILE_REMOVED);

   private final String label;
   private final EventCreator eventCreator;

   private TaskType(String label, EventCreator eventCreator) {
      this.label = label;
      this.eventCreator = eventCreator;
   }

   public String getLabel() {
      return this.label;
   }

   public EventCreator getEventCreator() {
      return this.eventCreator;
   }

   public boolean isOneOf(TaskType... types) {
      if (types == null) {
         return false;
      } else {
         TaskType[] var2 = types;
         int var3 = types.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            TaskType t = var2[var4];
            if (this == t) {
               return true;
            }
         }

         return false;
      }
   }

   // $FF: synthetic method
   private static TaskType[] $values() {
      return new TaskType[]{CREATE_EMPTY_FILE, CHANGE_EXISTING_FILE, REMOVE_FILE};
   }
}
