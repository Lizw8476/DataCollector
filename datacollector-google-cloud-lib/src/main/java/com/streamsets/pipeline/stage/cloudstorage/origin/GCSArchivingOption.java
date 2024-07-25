package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum GCSArchivingOption implements Label {
   MOVE_TO_PREFIX("Move into another prefix"),
   MOVE_TO_BUCKET("Move into another bucket"),
   COPY_TO_PREFIX("Copy into another prefix"),
   COPY_TO_BUCKET("Copy into another bucket");

   private final String label;

   private GCSArchivingOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static GCSArchivingOption[] $values() {
      return new GCSArchivingOption[]{MOVE_TO_PREFIX, MOVE_TO_BUCKET, COPY_TO_PREFIX, COPY_TO_BUCKET};
   }
}
