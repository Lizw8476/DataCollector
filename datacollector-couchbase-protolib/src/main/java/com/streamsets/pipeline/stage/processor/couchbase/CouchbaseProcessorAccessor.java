package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAccessor;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocation;
import java.util.List;

public interface CouchbaseProcessorAccessor extends CouchbaseAccessor {
   List processKV(List var1, RecordProcessor var2, ErrorRecordHandler var3);

   Object processKVDocument(Record var1, CouchbaseLocation var2, String var3);

   Object processKVSubdocument(Record var1, CouchbaseLocation var2, String var3, List var4);

   List processN1QL(List var1, RecordProcessor var2, ErrorRecordHandler var3);

   Object processN1QLQuery(Record var1, String var2);

   Object emptyFuture();

   OnRecordErrorException handlerCouchbaseError(Record var1, Throwable var2);

   public interface ErrorRecordHandler {
      void handle(Record var1, Throwable var2);
   }

   public interface RecordProcessor {
      Object process(Record var1);
   }
}
