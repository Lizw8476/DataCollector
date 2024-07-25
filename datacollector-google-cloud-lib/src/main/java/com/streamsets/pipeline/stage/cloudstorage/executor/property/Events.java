package com.streamsets.pipeline.stage.cloudstorage.executor.property;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class Events {
   public static EventCreator OBJECT_CREATED;
   public static EventCreator OBJECT_COPIED;
   public static EventCreator OBJECT_MOVED;
   public static EventCreator OBJECT_CHANGED;

   private Events() {
   }

   static {
      OBJECT_CREATED = (new EventCreator.Builder("gcs-object-created", 1)).withRequiredField(EventAttribute.OBJECT_BUCKET.getLabel()).withRequiredField(EventAttribute.OBJECT_NAME.getLabel()).build();
      OBJECT_COPIED = (new EventCreator.Builder("gcs-object-copied", 1)).withRequiredField(EventAttribute.SOURCE_OBJECT_BUCKET.getLabel()).withRequiredField(EventAttribute.SOURCE_OBJECT_NAME.getLabel()).withRequiredField(EventAttribute.TARGET_OBJECT_BUCKET.getLabel()).withRequiredField(EventAttribute.TARGET_OBJECT_NAME.getLabel()).build();
      OBJECT_MOVED = (new EventCreator.Builder("gcs-object-moved", 1)).withRequiredField(EventAttribute.SOURCE_OBJECT_BUCKET.getLabel()).withRequiredField(EventAttribute.SOURCE_OBJECT_NAME.getLabel()).withRequiredField(EventAttribute.TARGET_OBJECT_BUCKET.getLabel()).withRequiredField(EventAttribute.TARGET_OBJECT_NAME.getLabel()).build();
      OBJECT_CHANGED = (new EventCreator.Builder("gcs-object-changed", 1)).withRequiredField(EventAttribute.OBJECT_BUCKET.getLabel()).withRequiredField(EventAttribute.OBJECT_NAME.getLabel()).build();
   }
}
