package com.streamsets.pipeline.stage.cloudstorage.executor.property;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum EventAttribute implements Label {
   OBJECT_BUCKET("object.bucket"),
   OBJECT_NAME("object.name"),
   SOURCE_OBJECT_BUCKET("source.object.bucket"),
   SOURCE_OBJECT_NAME("source.object.name"),
   TARGET_OBJECT_BUCKET("target.object.bucket"),
   TARGET_OBJECT_NAME("target.object.name");

   private final String label;

   private EventAttribute(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EventAttribute[] $values() {
      return new EventAttribute[]{OBJECT_BUCKET, OBJECT_NAME, SOURCE_OBJECT_BUCKET, SOURCE_OBJECT_NAME, TARGET_OBJECT_BUCKET, TARGET_OBJECT_NAME};
   }
}
