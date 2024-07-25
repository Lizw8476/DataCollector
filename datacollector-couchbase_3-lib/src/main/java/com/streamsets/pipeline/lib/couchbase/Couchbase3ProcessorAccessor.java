package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.processor.couchbase.CouchbaseProcessorAccessor;
import com.streamsets.pipeline.stage.processor.couchbase.CouchbaseProcessorConfigBean;
import java.util.List;
import reactor.core.publisher.Mono;

public class Couchbase3ProcessorAccessor extends Couchbase3Accessor implements CouchbaseProcessorAccessor {
   private final CouchbaseProcessorConfigBean config;

   public Couchbase3ProcessorAccessor(CouchbaseProcessorConfigBean config, Processor.Context context) {
      super(config.connection, context);
      this.config = config;
   }

   public List processKV(List records, CouchbaseProcessorAccessor.RecordProcessor processor, CouchbaseProcessorAccessor.ErrorRecordHandler errorRecordHandler) {
      return null;
   }

   public Mono processKVDocument(Record record, CouchbaseLocation location, String key) {
      return null;
   }

   public Mono processKVSubdocument(Record record, CouchbaseLocation location, String key, List subdocs) {
      return null;
   }

   public List processN1QL(List records, CouchbaseProcessorAccessor.RecordProcessor processor, CouchbaseProcessorAccessor.ErrorRecordHandler errorRecordHandler) {
      return null;
   }

   public Mono processN1QLQuery(Record record, String n1qlQuery) {
      return null;
   }

   public Mono emptyFuture() {
      return null;
   }

   public OnRecordErrorException handlerCouchbaseError(Record record, Throwable throwable) {
      return null;
   }
}
