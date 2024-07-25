package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;

@EventDef(
   type = "no-more-bucket-data",
   description = "Generated when the origin completes processing all data within a bucket.",
   version = 1
)
public class NoMoreBucketDataEvent {
   public static final String NO_MORE_BUCKET_DATA = "no-more-bucket-data";
   public static final int VERSION = 1;
   @EventFieldDef(
      name = "scope",
      description = "The scope associated with the bucket."
   )
   public static final String SCOPE_FIELD = "scope";
   @EventFieldDef(
      name = "collection",
      description = "The collection associated with the bucket."
   )
   public static final String COLLECTION_FIELD = "collection";
   @EventFieldDef(
      name = "bucket",
      description = "The bucket that has been processed."
   )
   public static final String BUCKET_FIELD = "bucket";
   @EventFieldDef(
      name = "documents",
      description = "The number of documents that have been processed."
   )
   public static final String DOCUMENTS_PROCESSED_FIELD = "documents";
   public static final EventCreator EVENT_CREATOR = (new EventCreator.Builder("no-more-bucket-data", 1)).withRequiredField("scope").withRequiredField("collection").withRequiredField("bucket").withRequiredField("documents").build();
}
