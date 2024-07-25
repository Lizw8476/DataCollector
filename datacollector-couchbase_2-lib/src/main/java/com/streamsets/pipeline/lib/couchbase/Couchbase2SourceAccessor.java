package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseLocationSelect;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseSourceAccessor;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseSourceConfigBean;
import java.util.List;

public class Couchbase2SourceAccessor extends Couchbase2Accessor implements CouchbaseSourceAccessor {
   public Couchbase2SourceAccessor(CouchbaseSourceConfigBean config, PushSource.Context context) {
      super(config.connection, context);
   }

   public List query(String query, Class target) {
      return null;
   }

   public List selectRowsQuery(CouchbaseLocationSelect location, int limit, long offset, Class target) {
      return null;
   }

   public long countRowsQuery(CouchbaseLocationSelect location) {
      return 0L;
   }
}
