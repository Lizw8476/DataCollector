package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.lib.connection.couchbase.AuthenticationType;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAdapter;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAdapterLoader;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocation;
import com.streamsets.pipeline.lib.couchbase.Errors;
import com.streamsets.pipeline.lib.couchbase.ValidationErrors;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CouchbaseTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(CouchbaseTarget.class);
   private static final int COUCHBASE_SDK3 = 3;
   private final CouchbaseAdapter adapter;
   private CouchbaseTargetAccessor couchbaseAccessor;
   private final CouchbaseTargetConfigBean config;
   private ErrorRecordHandler errorRecordHandler;
   private DataGeneratorFactory generatorFactory;
   private ELVars elVars;
   private ELEval documentKeyELEval;
   private ELEval documentTtlELEval;
   private ELEval subdocPathELEval;
   private CouchbaseLocation location = null;

   public CouchbaseTarget(CouchbaseTargetConfigBean config) {
      this.config = config;
      this.adapter = CouchbaseAdapterLoader.adapter();
   }

   protected List init() {
      List issues = super.init();
      if (!this.adapter.isSupportedStage(this.getContext())) {
         throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_18, new Object[]{((Target.Context)this.getContext()).getStageInfo().getName(), this.adapter.version()});
      } else {
         List issuesUnsupportedVariables = this.unsupportedVariables();
         if (!issuesUnsupportedVariables.isEmpty()) {
            issues.addAll(issuesUnsupportedVariables);
            return issues;
         } else {
            this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
            this.elVars = ((Target.Context)this.getContext()).createELVars();
            if (this.config.documentKeyEL == null || this.config.documentKeyEL.isEmpty()) {
               LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_05, new Object[]{"config.documentKeyEL"}));
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DOCUMENT.name(), "config.documentKeyEL", ValidationErrors.COUCHBASE_VALIDATION_05, new Object[0]));
            }

            if (this.config.documentTtlEL == null || this.config.documentTtlEL.isEmpty()) {
               this.config.documentTtlEL = "0";
            }

            this.documentKeyELEval = ((Target.Context)this.getContext()).createELEval("documentKeyEL");
            this.documentTtlELEval = ((Target.Context)this.getContext()).createELEval("documentTtlEL");
            this.subdocPathELEval = ((Target.Context)this.getContext()).createELEval("subdocPathEL");
            if (this.config.dataFormat == null) {
               LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_06, new Object[]{"config.dataFormat"}));
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DATA_FORMAT.name(), "config.dataFormat", ValidationErrors.COUCHBASE_VALIDATION_06, new Object[0]));
               return issues;
            } else {
               this.config.dataFormatConfig.init(this.getContext(), this.config.dataFormat, Groups.DATA_FORMAT.name(), "config.dataFormat", issues);
               this.config.dataFormatConfig.jsonMode = JsonMode.MULTIPLE_OBJECTS;
               this.generatorFactory = this.config.dataFormatConfig.getDataGeneratorFactory();
               this.couchbaseAccessor = this.adapter.createAccessor(this.config, (Target.Context)this.getContext());
               issues.addAll(this.couchbaseAccessor.init());
               if (issues.isEmpty()) {
                  this.location = new CouchbaseLocation(this.config.location.bucket, this.config.location.scope, this.config.location.collection);
                  issues.addAll(this.couchbaseAccessor.initLocation(this.location, Groups.COUCHBASE.name(), "config.location.bucket"));
               }

               return issues;
            }
         }
      }
   }

   private List unsupportedVariables() {
      List issues = super.init();

      try {
         this.config.persistTo.get();
      } catch (IllegalArgumentException var5) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DOCUMENT.name(), "config.persistTo", ValidationErrors.COUCHBASE_VALIDATION_17, new Object[]{"Persist To", this.adapter.version()}));
      }

      try {
         this.config.replicateTo.get();
      } catch (IllegalArgumentException var4) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DOCUMENT.name(), "config.replicateTo", ValidationErrors.COUCHBASE_VALIDATION_17, new Object[]{"Replicate To", this.adapter.version()}));
      }

      if (!this.config.durabilityMethod.equals(DurabilityMethodType.POLL_BASED) && this.adapter.version() < 3) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DOCUMENT.name(), "config.durabilityMethod", ValidationErrors.COUCHBASE_VALIDATION_17, new Object[]{"Durability Method", this.adapter.version()}));

         try {
            this.config.durabilityLevel.get();
         } catch (IllegalArgumentException var3) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DOCUMENT.name(), "config.durabilityLevel", ValidationErrors.COUCHBASE_VALIDATION_17, new Object[]{"Durability Level", this.adapter.version()}));
         }
      }

      if (this.config.connection.credentials.version == AuthenticationType.BUCKET && this.adapter.version() >= 3) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.COUCHBASE.name(), "config.connection.version", ValidationErrors.COUCHBASE_VALIDATION_17, new Object[]{"Authentication mode", this.adapter.version()}));
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      List records = new ArrayList();
      Iterator var10000 = batch.getRecords();
      Objects.requireNonNull(records);
      var10000.forEachRemaining(records::add);

      try {
         this.couchbaseAccessor.writeRecords(records, this::writeSimpleRecord, this::handleErrorRecord);
      } catch (Exception var4) {
         LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_01, var4, new Object[]{"config.connection.userPassword", var4.getMessage()}));
         throw new StageException(Errors.COUCHBASE_01, new Object[]{var4.getMessage(), var4});
      }
   }

   private Object writeSimpleRecord(Record record) {
      try {
         return this.writeRecord(record);
      } catch (OnRecordErrorException var3) {
         this.errorRecordHandler.onError(var3);
         return this.couchbaseAccessor.emptyFuture();
      }
   }

   private void handleErrorRecord(Record record, Throwable throwable) {
      OnRecordErrorException onRecordErrorException = this.couchbaseAccessor.handlerCouchbaseError(record, throwable);
      this.errorRecordHandler.onError(onRecordErrorException);
   }

   private Object writeRecord(Record record) throws OnRecordErrorException {
      ByteArrayOutputStream baos = new ByteArrayOutputStream();

      try {
         DataGenerator generator = this.generatorFactory.getGenerator(baos);

         try {
            generator.write(record);
         } catch (Throwable var16) {
            if (generator != null) {
               try {
                  generator.close();
               } catch (Throwable var9) {
                  var16.addSuppressed(var9);
               }
            }

            throw var16;
         }

         if (generator != null) {
            generator.close();
         }
      } catch (DataGeneratorException | IOException var17) {
         LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_19, var17, new Object[]{record, var17.getMessage()}));
         throw new OnRecordErrorException(record, Errors.COUCHBASE_19, new Object[]{var17});
      }

      RecordEL.setRecordInContext(this.elVars, record);
      TimeNowEL.setTimeNowInContext(this.elVars, new Date());
      long cas = 0L;
      String subdocPath = "";

      String key;
      try {
         key = (String)this.documentKeyELEval.eval(this.elVars, this.config.documentKeyEL, String.class);
      } catch (ELEvalException var15) {
         LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_16, var15, new Object[]{var15.getMessage(), record}));
         throw new OnRecordErrorException(record, Errors.COUCHBASE_16, new Object[]{var15});
      }

      int ttl;
      try {
         ttl = (Integer)this.documentTtlELEval.eval(this.elVars, this.config.documentTtlEL, Integer.TYPE);
      } catch (ELEvalException var14) {
         LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_17, var14, new Object[]{record, var14.getMessage()}));
         throw new OnRecordErrorException(record, Errors.COUCHBASE_17, new Object[]{var14});
      }

      if (ttl < 0) {
         LOG.error(ErrorLogFormatter.formatError(Errors.COUCHBASE_36, new Object[0]));
         throw new OnRecordErrorException(record, Errors.COUCHBASE_36, new Object[]{new RuntimeException()});
      } else {
         if (this.config.subdocPathEL != null && !this.config.subdocPathEL.isEmpty()) {
            try {
               subdocPath = (String)this.subdocPathELEval.eval(this.elVars, this.config.subdocPathEL, String.class);
            } catch (ELEvalException var13) {
               LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_18, var13, new Object[]{record, var13.getMessage()}));
               throw new OnRecordErrorException(record, Errors.COUCHBASE_18, new Object[]{var13});
            }
         }

         if (key.isEmpty()) {
            LOG.error(ErrorLogFormatter.formatError(Errors.COUCHBASE_07, new Object[0]));
            throw new OnRecordErrorException(record, Errors.COUCHBASE_07, new Object[]{new RuntimeException()});
         } else {
            if (this.config.useCas && record.getHeader().getAttribute("couchbase.cas") != null) {
               try {
                  cas = Long.parseLong(record.getHeader().getAttribute("couchbase.cas"));
               } catch (Exception var12) {
                  LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_15, var12, new Object[]{record, var12.getMessage()}));
                  throw new OnRecordErrorException(record, Errors.COUCHBASE_15, new Object[]{var12});
               }
            }

            if (this.config.allowSubdoc && this.couchbaseAccessor.checkIfDocumentExists(this.location, key) && this.config.dataFormat.equals(DataFormat.JSON) && !subdocPath.isEmpty()) {
               try {
                  return this.writeSubdoc(key, ttl, cas, baos, subdocPath, record);
               } catch (Exception var10) {
                  LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_11, var10, new Object[]{record, var10.getMessage()}));
                  throw new OnRecordErrorException(record, Errors.COUCHBASE_11, new Object[]{var10});
               }
            } else {
               try {
                  return this.writeDoc(key, ttl, cas, baos, record);
               } catch (Exception var11) {
                  LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_10, var11, new Object[]{record, var11.getMessage()}));
                  throw new OnRecordErrorException(record, Errors.COUCHBASE_10, new Object[]{var11});
               }
            }
         }
      }
   }

   private WriteOperationType getOperationFromHeader(Record record, String key) {
      String op = record.getHeader().getAttribute("sdc.operation.type");
      if (op != null && !op.isEmpty()) {
         int opCode;
         try {
            opCode = Integer.parseInt(op);
         } catch (NumberFormatException var6) {
            LOG.error(ErrorLogFormatter.formatException(Errors.COUCHBASE_08, var6, new Object[]{record, var6.getMessage()}));
            throw new OnRecordErrorException(record, Errors.COUCHBASE_08, new Object[]{var6});
         }

         switch (opCode) {
            case 1:
               return WriteOperationType.INSERT;
            case 2:
               return WriteOperationType.DELETE;
            case 3:
               return WriteOperationType.REPLACE;
            case 4:
               return WriteOperationType.UPSERT;
            default:
               switch (this.config.unsupportedOperation) {
                  case DISCARD:
                     LOG.debug("Unsupported operation for key: {}. Discarding record per configuration.", key);
                     return null;
                  case TOERROR:
                     LOG.debug("Unsupported operation for key: {}. Sending record to error configuration.", key);
                     throw new OnRecordErrorException(record, Errors.COUCHBASE_09, new Object[0]);
                  default:
                     LOG.debug("Unsupported operation for key: {}. Using default write operation per configuration.", key);
                     return this.config.defaultWriteOperation;
               }
         }
      } else {
         return this.config.defaultWriteOperation;
      }
   }

   private Object writeDoc(String key, int ttl, long cas, ByteArrayOutputStream baos, Record record) {
      WriteOperationType opType = this.getOperationFromHeader(record, key);
      if (opType == null) {
         return null;
      } else {
         Object content = this.couchbaseAccessor.getContent(this.config.dataFormat, this.config.dataFormatConfig.charset, baos);
         switch (opType) {
            case DELETE:
               LOG.debug("DELETE key: {}, CAS: {}", key, cas);
               return this.couchbaseAccessor.remove(this.location, key, content, cas);
            case INSERT:
               LOG.debug("INSERT key: {}, TTL: {}", key, ttl);
               return this.couchbaseAccessor.insert(this.location, key, content, (long)ttl, cas);
            case REPLACE:
               LOG.debug("REPLACE key: {}, TTL: {}, CAS: {}", new Object[]{key, ttl, cas});
               return this.couchbaseAccessor.replace(this.location, key, content, (long)ttl, cas);
            case UPSERT:
               LOG.debug("UPSERT key: {}, TTL: {}, CAS: {}", new Object[]{key, ttl, cas});
               return this.couchbaseAccessor.upsert(this.location, key, content, (long)ttl, cas);
            default:
               return this.couchbaseAccessor.emptyFuture();
         }
      }
   }

   private Object writeSubdoc(String key, int ttl, long cas, ByteArrayOutputStream baos, String subdocPath, Record record) {
      Object content = this.couchbaseAccessor.getFragContent(this.config.dataFormatConfig.charset, baos, subdocPath);
      switch (this.config.subdocOperation) {
         case DELETE:
            LOG.debug("Sub-document DELETE key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
            return this.couchbaseAccessor.deleteSubdoc(this.location, key, subdocPath, (long)ttl, cas);
         case INSERT:
            LOG.debug("Sub-document INSERT key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
            return this.couchbaseAccessor.insertSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
         case REPLACE:
            LOG.debug("Sub-document REPLACE key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
            return this.couchbaseAccessor.replaceSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
         case UPSERT:
            LOG.debug("Sub-document UPSERT key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
            return this.couchbaseAccessor.upsertSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
         case ARRAY_APPEND:
            LOG.debug("Sub-document ARRAY_PREPEND key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
            return this.couchbaseAccessor.arrayAppendSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
         case ARRAY_PREPEND:
            LOG.debug("Sub-document ARRAY_APPEND key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
            return this.couchbaseAccessor.arrayPrependSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
         case ARRAY_ADD_UNIQUE:
            LOG.debug("Sub-document ARRAY_ADD_UNIQUE key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
            return this.couchbaseAccessor.arrayAddUniqueSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
         case DEFAULT:
            WriteOperationType opType = this.getOperationFromHeader(record, key);
            if (opType == null) {
               return this.couchbaseAccessor.emptyFuture();
            } else {
               switch (opType) {
                  case DELETE:
                     LOG.debug("Sub-document DELETE key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
                     return this.couchbaseAccessor.deleteSubdoc(this.location, key, subdocPath, (long)ttl, cas);
                  case INSERT:
                     LOG.debug("Sub-document INSERT key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
                     return this.couchbaseAccessor.insertSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
                  case REPLACE:
                     LOG.debug("Sub-document REPLACE key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
                     return this.couchbaseAccessor.replaceSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
                  case UPSERT:
                     LOG.debug("Sub-document UPSERT key: {}, sub-document path: {}, TTL: {}, CAS: {}", new Object[]{key, subdocPath, ttl, cas});
                     return this.couchbaseAccessor.upsertSubdoc(this.location, key, subdocPath, content, (long)ttl, cas);
                  default:
                     return this.couchbaseAccessor.emptyFuture();
               }
            }
         default:
            switch (this.config.unsupportedOperation) {
               case DISCARD:
                  LOG.debug("Unsupported sub-document operation: {} for key: {}. Discarding record per configuration.", this.config.subdocOperation, key);
                  return this.couchbaseAccessor.emptyFuture();
               case TOERROR:
                  LOG.debug("Unsupported sub-document operation: {} for key: {}. Sending record to error per configuration.", this.config.subdocOperation, key);
                  throw new OnRecordErrorException(record, Errors.COUCHBASE_14, new Object[]{new RuntimeException()});
               default:
                  LOG.debug("Unsupported sub-document operation: {} for key: {}. Using default write operation per configuration.", this.config.subdocOperation, key);
                  return this.couchbaseAccessor.emptyFuture();
            }
      }
   }

   public void destroy() {
      if (this.couchbaseAccessor != null) {
         this.couchbaseAccessor.close();
      }

      super.destroy();
   }
}
