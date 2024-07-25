package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.lib.couchbase.CouchbaseAccessor;
import java.util.List;

public interface CouchbaseSourceAccessor extends CouchbaseAccessor {
   List query(String var1, Class var2);

   List selectRowsQuery(CouchbaseLocationSelect var1, int var2, long var3, Class var5);

   long countRowsQuery(CouchbaseLocationSelect var1);
}
