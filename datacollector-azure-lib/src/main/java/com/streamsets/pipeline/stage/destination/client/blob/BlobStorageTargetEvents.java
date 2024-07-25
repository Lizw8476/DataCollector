package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.event.EventCreator;

public class BlobStorageTargetEvents {
   private static final String CONTAINER = "container";
   private static final String BLOB_NAME = "blobName";
   private static final String RECORD_COUNT = "recordCount";
   private static final EventCreator BLOB_WRITTEN_CREATOR = (new EventCreator.Builder("Azure Blob Written", 1)).withRequiredField("container").withRequiredField("blobName").withRequiredField("recordCount").build();

   public static EventRecord createBlobWrittenEvent(Target.Context context, String container, String blobName, long recordCount) {
      return BLOB_WRITTEN_CREATOR.create(context).with("container", container).with("blobName", blobName).with("recordCount", recordCount).create();
   }

   private BlobStorageTargetEvents() {
   }
}
