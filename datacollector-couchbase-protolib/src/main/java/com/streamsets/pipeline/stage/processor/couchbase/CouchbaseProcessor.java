package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseProcessor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAdapter;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAdapterLoader;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocation;
import com.streamsets.pipeline.lib.couchbase.Errors;
import com.streamsets.pipeline.lib.couchbase.ValidationErrors;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CouchbaseProcessor extends BaseProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(CouchbaseProcessor.class);
   private final CouchbaseProcessorConfigBean config;
   private final CouchbaseAdapter adapter;
   private CouchbaseProcessorAccessor accessor = null;
   private CouchbaseLocation location = null;
   private ELVars elVars = null;
   private ErrorRecordHandler errorRecordHandler;

   public CouchbaseProcessor(CouchbaseProcessorConfigBean config) {
      this.config = config;
      this.adapter = CouchbaseAdapterLoader.adapter();
   }

   protected List init() {
      List issues = super.init();
      if (!this.adapter.isSupportedStage(this.getContext())) {
         throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_18, new Object[]{((Processor.Context)this.getContext()).getStageInfo().getName(), this.adapter.version()});
      } else {
         this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
         this.elVars = ((Processor.Context)this.getContext()).createELVars();
         this.accessor = this.adapter.createAccessor(this.config, (Processor.Context)this.getContext());
         issues.addAll(this.accessor.init());
         if (issues.isEmpty()) {
            this.location = new CouchbaseLocation(this.config.location.bucket, this.config.location.scope, this.config.location.collection);
            issues.addAll(this.accessor.initLocation(this.location, "COUCHBASE", "config.location.bucket"));
         }

         return issues;
      }
   }

   public void process(Batch batch, BatchMaker batchMaker) throws StageException {
      List records = new ArrayList();
      Iterator var10000 = batch.getRecords();
      Objects.requireNonNull(records);
      var10000.forEachRemaining(records::add);

      List successes;
      try {
         if (this.config.lookupType == LookupType.KV) {
            successes = this.accessor.processKV(records, this::processKVSimpleRecord, this::handleErrorRecord);
         } else {
            successes = this.accessor.processN1QL(records, this::processN1QLSimpleRecord, this::handleErrorRecord);
         }
      } catch (Exception var6) {
         throw new StageException(Errors.COUCHBASE_01, new Object[]{var6.getMessage(), var6});
      }

      Objects.requireNonNull(batchMaker);
      successes.forEach((x$0) -> {
         batchMaker.addRecord(x$0, new String[0]);
      });
   }

   private Object processKVSimpleRecord(Record record) {
      try {
         return this.processKVRecord(record);
      } catch (OnRecordErrorException var3) {
         this.errorRecordHandler.onError(var3);
         return this.accessor.emptyFuture();
      }
   }

   private Object processN1QLSimpleRecord(Record record) {
      try {
         return this.processN1QLRecord(record);
      } catch (OnRecordErrorException var3) {
         this.errorRecordHandler.onError(var3);
         return this.accessor.emptyFuture();
      }
   }

   private Object processKVRecord(Record record) {
      RecordEL.setRecordInContext(this.elVars, record);

      String key;
      try {
         key = (String)((Processor.Context)this.getContext()).createELEval("documentKeyEL").eval(this.elVars, this.config.documentKeyEL, String.class);
      } catch (ELEvalException var6) {
         throw new OnRecordErrorException(record, Errors.COUCHBASE_16, new Object[]{var6});
      }

      if (key.isEmpty() && this.config.missingValueOperation.equals(MissingValueType.ERROR)) {
         throw new OnRecordErrorException(record, Errors.COUCHBASE_07, new Object[0]);
      } else if (this.config.useSubdoc) {
         List subdocs = new ArrayList();
         Iterator var4 = this.config.subdocMappingConfigs.iterator();

         while(var4.hasNext()) {
            MappingConfig subdocConfig = (MappingConfig)var4.next();
            if (!subdocConfig.property.isEmpty() && !subdocConfig.sdcField.isEmpty()) {
               subdocs.add(subdocConfig.property);
            }
         }

         if (subdocs.isEmpty()) {
            throw new OnRecordErrorException(record, Errors.COUCHBASE_37, new Object[0]);
         } else {
            return this.accessor.processKVSubdocument(record, this.location, key, subdocs);
         }
      } else {
         return this.accessor.processKVDocument(record, this.location, key);
      }
   }

   private void handleErrorRecord(Record record, Throwable throwable) {
      OnRecordErrorException onRecordErrorException = this.accessor.handlerCouchbaseError(record, throwable);
      this.errorRecordHandler.onError(onRecordErrorException);
   }

   private Object processN1QLRecord(Record record) {
      RecordEL.setRecordInContext(this.elVars, record);

      String n1qlQuery;
      try {
         n1qlQuery = (String)((Processor.Context)this.getContext()).createELEval("n1qlQueryEL").eval(this.elVars, this.config.n1qlQueryEL, String.class);
      } catch (ELEvalException var4) {
         LOG.debug("N1QL query is unparsable");
         throw new OnRecordErrorException(record, Errors.COUCHBASE_22, new Object[]{var4});
      }

      return this.accessor.processN1QLQuery(record, n1qlQuery);
   }

   public void destroy() {
      if (this.accessor != null) {
         this.accessor.close();
      }

      super.destroy();
   }
}
