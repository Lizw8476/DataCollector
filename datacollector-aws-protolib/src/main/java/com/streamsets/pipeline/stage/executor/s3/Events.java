package com.streamsets.pipeline.stage.executor.s3;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class Events {
   public static EventCreator FILE_COPIED = (new EventCreator.Builder("file-moved", 1)).withRequiredField("object_key").build();
   public static EventCreator FILE_CREATED = (new EventCreator.Builder("file-created", 1)).withRequiredField("object_key").build();
   public static EventCreator FILE_CHANGED = (new EventCreator.Builder("file-changed", 1)).withRequiredField("object_key").build();

   private Events() {
   }
}
