package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.connection.couchbase.CouchbaseConnection;
import com.streamsets.pipeline.stage.destination.couchbase.CouchbaseTargetAccessor;
import com.streamsets.pipeline.stage.destination.couchbase.CouchbaseTargetConfigBean;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseSourceAccessor;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseSourceConfigBean;
import com.streamsets.pipeline.stage.processor.couchbase.CouchbaseProcessorAccessor;
import com.streamsets.pipeline.stage.processor.couchbase.CouchbaseProcessorConfigBean;

public interface CouchbaseAdapter {
   boolean isSupportedStage(Stage.Context var1);

   int version();

   CouchbaseTargetAccessor createAccessor(CouchbaseTargetConfigBean var1, Target.Context var2);

   CouchbaseSourceAccessor createAccessor(CouchbaseSourceConfigBean var1, PushSource.Context var2);

   CouchbaseProcessorAccessor createAccessor(CouchbaseProcessorConfigBean var1, Processor.Context var2);

   CouchbaseAccessor createAccessor(CouchbaseConnection var1, Stage.Context var2);
}
