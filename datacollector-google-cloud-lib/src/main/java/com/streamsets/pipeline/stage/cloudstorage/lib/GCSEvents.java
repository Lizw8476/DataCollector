package com.streamsets.pipeline.stage.cloudstorage.lib;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class GCSEvents {
   public static final String BUCKET = "bucket";
   public static final String OBJECT_KEY = "objectKey";
   public static final String RECORD_COUNT = "recordCount";
   public static EventCreator GCS_OBJECT_WRITTEN = (new EventCreator.Builder("GCS Object Written", 1)).withRequiredField("bucket").withRequiredField("objectKey").withRequiredField("recordCount").build();

   private GCSEvents() {
   }
}
