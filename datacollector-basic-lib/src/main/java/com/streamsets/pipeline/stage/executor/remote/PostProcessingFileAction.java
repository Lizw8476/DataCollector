package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.api.Label;

public enum PostProcessingFileAction implements Label {
   DELETE_FILE("Delete file"),
   MOVE_FILE("Move file");

   private final String label;

   private PostProcessingFileAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PostProcessingFileAction[] $values() {
      return new PostProcessingFileAction[]{DELETE_FILE, MOVE_FILE};
   }
}
