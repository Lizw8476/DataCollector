package com.streamsets.pipeline.lib.couchbase;

import com.couchbase.client.java.document.JsonDocument;
import com.couchbase.client.java.document.json.JsonObject;
import com.couchbase.client.java.error.DocumentAlreadyExistsException;
import com.couchbase.client.java.error.DocumentDoesNotExistException;
import com.couchbase.client.java.query.AsyncN1qlQueryRow;
import com.couchbase.client.java.query.N1qlParams;
import com.couchbase.client.java.query.N1qlQuery;
import com.couchbase.client.java.subdoc.AsyncLookupInBuilder;
import com.couchbase.client.java.subdoc.DocumentFragment;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.util.JsonUtil;
import com.streamsets.pipeline.stage.processor.couchbase.CouchbaseProcessorAccessor;
import com.streamsets.pipeline.stage.processor.couchbase.CouchbaseProcessorConfigBean;
import com.streamsets.pipeline.stage.processor.couchbase.MappingConfig;
import com.streamsets.pipeline.stage.processor.couchbase.MissingValueType;
import com.streamsets.pipeline.stage.processor.couchbase.MultipleValueType;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rx.Observable;

public class Couchbase2ProcessorAccessor extends Couchbase2Accessor implements CouchbaseProcessorAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(Couchbase2ProcessorAccessor.class);
   private final CouchbaseProcessorConfigBean config;
   private final Processor.Context context;

   public Couchbase2ProcessorAccessor(CouchbaseProcessorConfigBean config, Processor.Context context) {
      super(config.connection, context);
      this.config = config;
      this.context = context;
   }

   public List processKV(List records, CouchbaseProcessorAccessor.RecordProcessor processor, CouchbaseProcessorAccessor.ErrorRecordHandler errorRecordHandler) {
      return (List)Observable.from(records).observeOn(this.connector.getScheduler()).flatMap((record) -> {
         return this.processRecord(record, processor, errorRecordHandler);
      }).toList().toBlocking().single();
   }

   public Observable processKVDocument(Record record, CouchbaseLocation location, String key) {
      return this.connector.bucket(location.getBucket()).get(key).defaultIfEmpty(JsonDocument.create(key)).timeout(this.config.connection.couchbase.kvTimeout, TimeUnit.MILLISECONDS).flatMap((doc) -> {
         return this.setDocumentInRecord(record, doc);
      }).onErrorResumeNext((throwable) -> {
         throw new OnRecordErrorException(record, Errors.COUCHBASE_21, new Object[]{throwable});
      });
   }

   public Observable processKVSubdocument(Record record, CouchbaseLocation location, String key, List subdocs) {
      AsyncLookupInBuilder builder = this.connector.bucket(location.getBucket()).lookupIn(key);
      Objects.requireNonNull(builder);
      subdocs.forEach((xva$0) -> {
         builder.get(new String[]{xva$0});
      });
      return builder.execute().timeout(this.config.connection.couchbase.kvTimeout, TimeUnit.MILLISECONDS).flatMap((frag) -> {
         return this.setFragmentInRecord(record, frag);
      }).onErrorResumeNext((throwable) -> {
         throw new OnRecordErrorException(record, Errors.COUCHBASE_20, new Object[]{throwable});
      });
   }

   public List processN1QL(List records, CouchbaseProcessorAccessor.RecordProcessor processor, CouchbaseProcessorAccessor.ErrorRecordHandler errorRecordHandler) {
      return (List)Observable.from(records).observeOn(this.connector.getScheduler()).flatMap((record) -> {
         return this.processRecord(record, processor, errorRecordHandler);
      }).toList().toBlocking().single();
   }

   private Observable processRecord(Record record, CouchbaseProcessorAccessor.RecordProcessor processor, CouchbaseProcessorAccessor.ErrorRecordHandler errorRecordHandler) {
      return ((Observable)processor.process(record)).onErrorResumeNext((throwable) -> {
         errorRecordHandler.handle(record, throwable);
         return Observable.empty();
      });
   }

   public Observable processN1QLQuery(Record record, String n1qlQuery) {
      AtomicInteger multiResultRecordsProcessed = new AtomicInteger(0);
      N1qlParams params = N1qlParams.build().adhoc(!this.config.n1qlPrepare).serverSideTimeout(this.config.n1qlTimeout, TimeUnit.MILLISECONDS).disableMetrics(false).pretty(false);
      return this.connector.bucket(this.config.location.bucket).query(N1qlQuery.simple(n1qlQuery, params)).timeout(this.config.n1qlTimeout, TimeUnit.MILLISECONDS).flatMap((result) -> {
         return result.errors().flatMap((e) -> {
            if (e != null) {
               LOG.debug("N1QL error: {}", e);
               throw new OnRecordErrorException(record, Errors.COUCHBASE_23, new Object[]{new RuntimeException(e.toString())});
            } else {
               return Observable.empty();
            }
         }).switchIfEmpty(result.info()).flatMap((info) -> {
            if (info.resultCount() == 0) {
               LOG.debug("No results returned for query: {}", n1qlQuery);
               if (this.config.missingValueOperation.equals(MissingValueType.ERROR)) {
                  throw new OnRecordErrorException(record, Errors.COUCHBASE_24, new Object[]{new RuntimeException(n1qlQuery)});
               }
            }

            return Observable.empty();
         }).switchIfEmpty(result.rows());
      }).flatMap((row) -> {
         return this.setN1QLRowInRecord(record, row, multiResultRecordsProcessed.addAndGet(1));
      }).onErrorResumeNext((throwable) -> {
         throw new OnRecordErrorException(record, Errors.COUCHBASE_23, new Object[]{throwable});
      });
   }

   public Observable emptyFuture() {
      return Observable.empty();
   }

   public OnRecordErrorException handlerCouchbaseError(Record record, Throwable exception) {
      OnRecordErrorException onRecordErrorException;
      if (exception instanceof DocumentDoesNotExistException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_26, new Object[]{exception.getMessage()});
      } else if (exception instanceof DocumentAlreadyExistsException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_49, new Object[]{exception.getMessage()});
      } else {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_01, new Object[]{exception.getMessage()});
      }

      return onRecordErrorException;
   }

   private Observable setFragmentInRecord(Record record, DocumentFragment frag) {
      if (frag.content(0) == null) {
         LOG.debug("Sub-document path not found");
         if (this.config.missingValueOperation.equals(MissingValueType.ERROR)) {
            throw new OnRecordErrorException(record, Errors.COUCHBASE_25, new Object[0]);
         }

         Observable.just(record);
      }

      Iterator var3 = this.config.subdocMappingConfigs.iterator();

      while(var3.hasNext()) {
         MappingConfig subdocMapping = (MappingConfig)var3.next();
         Object fragJson = frag.content(subdocMapping.property);
         if (fragJson == null) {
            LOG.debug("Fragment Json emtpy");
            if (this.config.missingValueOperation.equals(MissingValueType.ERROR)) {
               throw new OnRecordErrorException(record, Errors.COUCHBASE_25, new Object[0]);
            }

            Observable.just(record);
         }

         try {
            record.set(subdocMapping.sdcField, JsonUtil.jsonToField(fragJson));
            record.getHeader().setAttribute("couchbase.cas", String.valueOf(frag.cas()));
         } catch (IOException var9) {
            try {
               record.set(subdocMapping.sdcField, JsonUtil.jsonToField(JsonObject.fromJson(fragJson.toString()).toMap()));
               record.getHeader().setAttribute("couchbase.cas", String.valueOf(frag.cas()));
            } catch (IOException var8) {
               throw new OnRecordErrorException(record, Errors.COUCHBASE_19, new Object[]{var8});
            }
         }
      }

      return Observable.just(record);
   }

   private Observable setDocumentInRecord(Record record, JsonDocument doc) {
      if (doc.content() == null) {
         LOG.debug("Document does not exist: {}", doc.id());
         if (this.config.missingValueOperation.equals(MissingValueType.ERROR)) {
            throw new OnRecordErrorException(record, Errors.COUCHBASE_26, new Object[0]);
         } else {
            return Observable.just(record);
         }
      } else {
         try {
            record.set(this.config.outputField, JsonUtil.jsonToField(((JsonObject)doc.content()).toMap()));
            record.getHeader().setAttribute("couchbase.cas", String.valueOf(doc.cas()));
            return Observable.just(record);
         } catch (IOException var4) {
            LOG.debug("Unable to set KV lookup in record for: {}", doc.id());
            throw new OnRecordErrorException(record, Errors.COUCHBASE_19, new Object[]{var4});
         }
      }
   }

   private Observable setN1QLRowInRecord(Record record, AsyncN1qlQueryRow row, int multiResultRecordsProcessed) {
      Record newRecord = this.context.cloneRecord(record, String.valueOf(multiResultRecordsProcessed));
      Iterator var5 = this.config.n1qlMappingConfigs.iterator();

      while(var5.hasNext()) {
         MappingConfig n1qlMapping = (MappingConfig)var5.next();
         if (this.config.multipleValueOperation == MultipleValueType.FIRST && multiResultRecordsProcessed > 1) {
            LOG.debug("Only populating output field with first record. Skipping additional result.");
            return Observable.empty();
         }

         Object property = row.value().get(n1qlMapping.property);
         if (property == null) {
            LOG.debug("Requested property not returned: {}", n1qlMapping.property);
            if (this.config.missingValueOperation.equals(MissingValueType.ERROR)) {
               throw new OnRecordErrorException(newRecord, Errors.COUCHBASE_27, new Object[0]);
            }

            Observable.just(record);
         }

         try {
            newRecord.set(n1qlMapping.sdcField, JsonUtil.jsonToField(property));
         } catch (IOException var11) {
            try {
               newRecord.set(n1qlMapping.sdcField, JsonUtil.jsonToField(JsonObject.fromJson(property.toString()).toMap()));
            } catch (IOException var10) {
               LOG.debug("Unable to set N1QL property in record");
               throw new OnRecordErrorException(newRecord, Errors.COUCHBASE_19, new Object[]{var10});
            }
         }
      }

      return Observable.just(newRecord);
   }
}
