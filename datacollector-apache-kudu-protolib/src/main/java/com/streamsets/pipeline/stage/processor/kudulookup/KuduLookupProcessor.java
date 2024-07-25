package com.streamsets.pipeline.stage.processor.kudulookup;

import com.google.common.base.Throwables;
import com.google.common.cache.LoadingCache;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.lib.kudu.Errors;
import com.streamsets.pipeline.stage.lib.kudu.KuduAccessor;
import com.streamsets.pipeline.stage.lib.kudu.KuduFieldMappingConfig;
import com.streamsets.pipeline.stage.processor.kv.LookupUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import org.apache.kudu.client.AsyncKuduClient;
import org.apache.kudu.client.AsyncKuduSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KuduLookupProcessor extends SingleLaneRecordProcessor {
   private static final String KUDU_TABLE = "kuduTableTemplate";
   private static final String KEY_MAPPING_CONFIGS = "keyColumnMapping";
   private static final String OUTPUT_MAPPING_CONFIG = "outputColumnMapping";
   private static final String EL_PREFIX = "${";
   private static final Logger LOG = LoggerFactory.getLogger(KuduLookupProcessor.class);
   private KuduLookupConfig conf;
   private ErrorRecordHandler errorRecordHandler;
   private final KuduAccessor accessor;
   private AsyncKuduClient kuduClient;
   private AsyncKuduSession kuduSession;
   private KuduLookupLoader store;
   private final List keyColumns = new ArrayList();
   private final Map columnToField = new HashMap();
   private ELEval tableNameEval;
   private ELVars tableNameVars;
   private LoadingCache cache;
   private CacheCleaner cacheCleaner;

   public KuduLookupProcessor(KuduLookupConfig conf) {
      this.conf = conf;
      this.accessor = new KuduAccessor(conf.connection);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.tableNameVars = ((Processor.Context)this.getContext()).createELVars();
      this.tableNameEval = ((Processor.Context)this.getContext()).createELEval("kuduTableTemplate");
      if (this.conf.keyColumnMapping.isEmpty()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "conf.keyColumnMapping", Errors.KUDU_30, new Object[0]));
      }

      if (this.conf.outputColumnMapping.isEmpty()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "conf.outputColumnMapping", Errors.KUDU_30, new Object[0]));
      }

      Iterator var2 = this.conf.keyColumnMapping.iterator();

      while(var2.hasNext()) {
         KuduFieldMappingConfig fieldConfig = (KuduFieldMappingConfig)var2.next();
         String columnName = this.conf.caseSensitive ? fieldConfig.columnName : fieldConfig.columnName.toLowerCase();
         this.keyColumns.add(columnName);
         this.columnToField.put(columnName, fieldConfig.field);
      }

      issues.addAll(this.accessor.verify(this.getContext()));
      if (issues.isEmpty()) {
         this.kuduClient = this.accessor.getAsyncKuduClient();
         this.kuduSession = this.accessor.newAsyncSession();
      }

      if (issues.isEmpty()) {
         if (this.conf.kuduTableTemplate.contains("${")) {
            ELUtils.validateExpression(this.conf.kuduTableTemplate, this.getContext(), com.streamsets.pipeline.stage.destination.kudu.Groups.KUDU.getLabel(), "kuduTableTemplate", Errors.KUDU_12, issues);
         } else {
            String tableName = this.conf.caseSensitive ? this.conf.kuduTableTemplate : this.conf.kuduTableTemplate.toLowerCase();

            try {
               if (!(Boolean)this.kuduClient.tableExists(tableName).join()) {
                  issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "conf.kuduTableTemplate", Errors.KUDU_01, new Object[]{tableName}));
               }
            } catch (Exception var5) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "conf.kuduTableTemplate", Errors.KUDU_03, new Object[]{var5}));
            }
         }
      }

      if (issues.isEmpty()) {
         this.store = new KuduLookupLoader(this.getContext(), this.kuduClient, this.keyColumns, this.columnToField, this.conf);
         this.cache = LookupUtils.buildCache(this.store, this.conf.cache, Optional.of(Collections.emptyList()));
         this.cacheCleaner = new CacheCleaner(this.cache, "KuduLookupProcessor", 600000L);
      }

      return issues;
   }

   public void destroy() {
      this.close();
      super.destroy();
   }

   public void close() {
      this.accessor.close();
      if (this.kuduSession != null && !this.kuduSession.isClosed()) {
         try {
            this.kuduSession.flush();
            List responses = (List)this.kuduSession.close().join();
            if (responses != null && !responses.isEmpty()) {
               responses.forEach((response) -> {
                  if (response.hasRowError()) {
                     throw new RuntimeException("Unexpected response from Kudu session close: " + response.getRowError().toString());
                  }
               });
            }
         } catch (InterruptedException var8) {
            LOG.error("Interrupted while closing Kudu session", var8);
         } catch (Exception var9) {
            LOG.error("Unexpected exception closing Kudu session", var9);
            throw new RuntimeException("Unexpected exception closing Kudu session", var9);
         }
      }

      if (this.kuduClient != null) {
         try {
            this.kuduClient.close();
         } catch (IllegalStateException var10) {
            LOG.warn("Kudu client was already closed", var10);
         } catch (Exception var11) {
            if (var11.getCause() == null || !(var11.getCause() instanceof IllegalStateException)) {
               LOG.error("Unexpected exception closing Kudu client", var11);
               throw new RuntimeException("Unexpected exception closing Kudu client", var11);
            }

            LOG.warn("Unexpected exception closing Kudu client", var11);
            LOG.warn("Kudu client was already closed", var11.getCause());
         } finally {
            this.kuduClient = null;
         }
      }

      super.destroy();
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      }

      super.process(batch, batchMaker);
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      RecordEL.setRecordInContext(this.tableNameVars, record);
      String tableName = (String)this.tableNameEval.eval(this.tableNameVars, this.conf.kuduTableTemplate, String.class);
      if (!this.conf.caseSensitive) {
         tableName = tableName.toLowerCase();
      }

      LOG.trace("Processing record:{}  TableName={}", record.toString(), tableName);

      try {
         try {
            KuduLookupKey key = this.generateLookupKey(record, tableName);
            List values = (List)((Optional)this.cache.get(key)).get();
            Iterator var6 = values.iterator();

            while(var6.hasNext()) {
               LookupItem value = (LookupItem)var6.next();
               if (value.defaultItem) {
                  if (values.size() != 1) {
                     throw new IllegalStateException("There should be only one default item in the cache for a key");
                  }

                  if (this.conf.cache.retryOnCacheMiss) {
                     this.cache.invalidate(key);
                  }
               }
            }

            if (values.isEmpty()) {
               if (this.conf.missingLookupBehavior == MissingValuesBehavior.SEND_TO_ERROR) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KUDU_31, new Object[0]));
               } else {
                  batchMaker.addRecord(record);
               }
            } else {
               switch (this.conf.multipleValuesBehavior) {
                  case FIRST_ONLY:
                     this.setFieldsInRecord(record, ((LookupItem)values.get(0)).values);
                     batchMaker.addRecord(record);
                     break;
                  case SPLIT_INTO_MULTIPLE_RECORDS:
                     int i = 0;
                     Iterator var13 = values.iterator();

                     while(var13.hasNext()) {
                        LookupItem lookupItem = (LookupItem)var13.next();
                        Record newRecord = ((Processor.Context)this.getContext()).cloneRecord(record, String.valueOf(i++));
                        this.setFieldsInRecord(newRecord, lookupItem.values);
                        batchMaker.addRecord(newRecord);
                     }

                     return;
                  default:
                     throw new IllegalStateException("Unknown multiple value behavior: " + this.conf.multipleValuesBehavior);
               }
            }
         } catch (UncheckedExecutionException | ExecutionException var10) {
            Throwables.propagateIfPossible(var10.getCause(), StageException.class);
            Throwables.propagateIfPossible(var10.getCause(), OnRecordErrorException.class);
            throw new IllegalStateException(var10);
         }
      } catch (OnRecordErrorException var11) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var11.getErrorCode(), var11.getParams()));
      }

   }

   private void setFieldsInRecord(Record record, Map fields) {
      String fieldPath;
      Field field;
      for(Iterator var3 = fields.entrySet().iterator(); var3.hasNext(); record.set(fieldPath, field)) {
         Map.Entry entry = (Map.Entry)var3.next();
         String columnName = (String)entry.getKey();
         fieldPath = (String)this.columnToField.get(columnName);
         field = (Field)entry.getValue();
         if (fieldPath == null) {
            Field root = record.get();
            switch (root.getType()) {
               case LIST:
                  fieldPath = "[" + root.getValueAsList().size() + "]";
                  Map cell = new HashMap();
                  cell.put("header", Field.create(columnName));
                  cell.put("value", field);
                  field = Field.create(cell);
                  break;
               case LIST_MAP:
               case MAP:
                  fieldPath = columnName;
            }
         }
      }

   }

   private KuduLookupKey generateLookupKey(Record record, String tableName) throws OnRecordErrorException {
      Map keyList = new HashMap();
      Iterator var4 = this.columnToField.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry key = (Map.Entry)var4.next();
         String fieldName = (String)key.getValue();
         if (!record.has(fieldName)) {
            throw new OnRecordErrorException(record, Errors.KUDU_32, new Object[]{fieldName});
         }

         keyList.put((String)key.getKey(), record.get(fieldName));
      }

      return new KuduLookupKey(tableName, keyList);
   }
}
