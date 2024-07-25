package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class S3Events {
   public static EventCreator S3_OBJECT_WRITTEN = (new EventCreator.Builder("S3 Object Written", 2)).withRequiredField("bucket").withRequiredField("objectKey").withRequiredField("recordCount").build();

   private S3Events() {
   }
}
