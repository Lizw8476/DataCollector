package com.streamsets.pipeline.lib.couchbase;

import java.util.List;

public interface CouchbaseAccessor {
   List init();

   List initLocation(CouchbaseLocation var1, String var2, String var3);

   void close();
}
