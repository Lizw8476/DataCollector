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
import java.util.Arrays;
import java.util.List;

public class Couchbase2Adapter implements CouchbaseAdapter {
   private static List supportedStages = Arrays.asList("com_streamsets_pipeline_stage_destination_couchbase_CouchbaseDTarget", "com_streamsets_pipeline_stage_processor_couchbase_CouchbaseDProcessor");

   public boolean isSupportedStage(Stage.Context context) {
      return supportedStages.contains(context.getStageInfo().getName());
   }

   public int version() {
      return 2;
   }

   public CouchbaseTargetAccessor createAccessor(CouchbaseTargetConfigBean configBean, Target.Context context) {
      return new Couchbase2TargetAccessor(configBean, context);
   }

   public CouchbaseSourceAccessor createAccessor(CouchbaseSourceConfigBean configBean, PushSource.Context context) {
      return new Couchbase2SourceAccessor(configBean, context);
   }

   public CouchbaseProcessorAccessor createAccessor(CouchbaseProcessorConfigBean configBean, Processor.Context context) {
      return new Couchbase2ProcessorAccessor(configBean, context);
   }

   public CouchbaseAccessor createAccessor(CouchbaseConnection connection, Stage.Context context) {
      return new Couchbase2Accessor(connection, context) {
      };
   }
}
