package com.streamsets.pipeline.stage.processor.hbase;

import com.google.common.base.Optional;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseProcessor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.hbase.api.HBaseConnectionHelper;
import com.streamsets.pipeline.hbase.api.HBaseFactory;
import com.streamsets.pipeline.hbase.api.HBaseProcessor;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.processor.Groups;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupConfig;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupParameterConfig;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseStore;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseConnectionHelper;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.kv.LookupMode;
import com.streamsets.pipeline.stage.processor.kv.LookupUtils;
import java.io.IOException;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.tuple.Pair;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseLookupProcessor extends BaseProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseLookupProcessor.class);
   private static final String ROW_EXPR = "rowExpr";
   private static final String COLUMN_EXPR = "columnExpr";
   private static final String TIMESTAMP_EXPR = "timestampExpr";
   private final HBaseLookupConfig conf;
   private ErrorRecordHandler errorRecordHandler;
   private ELEval keyExprEval;
   private ELEval columnExprEval;
   private ELEval timestampExprEval;
   private HBaseStore store;
   private LoadingCache cache;
   private CacheCleaner cacheCleaner;
   private HBaseConnectionHelper hbaseConnectionHelper;

   public HBaseLookupProcessor(HBaseLookupConfig conf) {
      if (null != conf.hBaseConnectionConfig.zookeeperQuorum) {
         conf.hBaseConnectionConfig.zookeeperQuorum = conf.hBaseConnectionConfig.zookeeperQuorum.trim().replace(" ", "");
      }

      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      HBaseProcessor hBaseProcessor = HBaseFactory.createProcessor(this.getContext(), this.conf, this.errorRecordHandler);
      this.hbaseConnectionHelper = hBaseProcessor.getHBaseConnectionHelper();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.keyExprEval = ((Processor.Context)this.getContext()).createELEval("rowExpr");
      this.columnExprEval = ((Processor.Context)this.getContext()).createELEval("columnExpr");
      this.timestampExprEval = ((Processor.Context)this.getContext()).createELEval("timestampExpr");
      if (this.conf.lookups.isEmpty()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(this.conf.lookups.toString(), this.conf.lookups.toString(), Errors.HBASE_36, new Object[0]));
      }

      Iterator var3 = this.conf.lookups.iterator();

      while(var3.hasNext()) {
         HBaseLookupParameterConfig lookup = (HBaseLookupParameterConfig)var3.next();
         if (lookup.rowExpr.length() < 1) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(lookup.rowExpr, lookup.rowExpr, Errors.HBASE_35, new Object[0]));
         } else {
            ELUtils.validateExpression(lookup.rowExpr, this.getContext(), Groups.HBASE.getLabel(), lookup.rowExpr, Errors.HBASE_38, issues);
         }

         ELUtils.validateExpression(lookup.columnExpr, this.getContext(), Groups.HBASE.getLabel(), lookup.columnExpr, Errors.HBASE_38, issues);
         ELUtils.validateExpression(lookup.timestampExpr, this.getContext(), Groups.HBASE.getLabel(), lookup.timestampExpr, Errors.HBASE_38, issues);
         if (lookup.outputFieldPath.length() < 1) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(lookup.outputFieldPath, lookup.outputFieldPath, Errors.HBASE_40, new Object[0]));
         }
      }

      if (issues.isEmpty()) {
         this.hbaseConnectionHelper.createHBaseConfiguration(issues, this.getContext(), Groups.HBASE.getLabel(), this.conf.hBaseConnectionConfig.hbaseConfDir, this.conf.hBaseConnectionConfig.tableName, this.conf.hBaseConnectionConfig.hbaseConfigs);
         AbstractHBaseConnectionHelper.validateQuorumConfigs(issues, this.getContext(), Groups.HBASE.getLabel(), this.conf.hBaseConnectionConfig.zookeeperQuorum, this.conf.hBaseConnectionConfig.zookeeperParentZNode, this.conf.hBaseConnectionConfig.clientPort);
         this.hbaseConnectionHelper.validateSecurityConfigs(issues, this.getContext(), Groups.HBASE.getLabel(), this.conf.hBaseConnectionConfig.hbaseUser, this.conf.hBaseConnectionConfig.kerberosAuth);
      }

      if (issues.isEmpty()) {
         AbstractHBaseConnectionHelper.setIfNotNull("hbase.zookeeper.quorum", this.conf.hBaseConnectionConfig.zookeeperQuorum);
         this.hbaseConnectionHelper.setConfigurationIntProperty("hbase.zookeeper.property.clientPort", this.conf.hBaseConnectionConfig.clientPort);
         AbstractHBaseConnectionHelper.setIfNotNull("zookeeper.znode.parent", this.conf.hBaseConnectionConfig.zookeeperParentZNode);
      }

      if (issues.isEmpty()) {
         try {
            this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               return this.hbaseConnectionHelper.checkConnectionAndTableExistence(issues, this.getContext(), Groups.HBASE.getLabel(), this.conf.hBaseConnectionConfig.tableName);
            });
         } catch (Exception var6) {
            LOG.warn("Unexpected exception {}", var6.toString());
            throw new RuntimeException(var6);
         }
      }

      if (issues.isEmpty()) {
         try {
            this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               this.keyExprEval = ((Processor.Context)this.getContext()).createELEval("rowExpr");
               this.store = new HBaseStore(hBaseProcessor);
               return null;
            });
         } catch (Exception var5) {
            LOG.error(Errors.HBASE_36.getMessage(), var5.toString(), var5);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(this.conf.hBaseConnectionConfig.tableName, this.conf.hBaseConnectionConfig.tableName, Errors.HBASE_36, new Object[]{var5.toString(), var5}));
         }

         this.cache = LookupUtils.buildCache(this.store, this.conf.cache);
         this.cacheCleaner = new CacheCleaner(this.cache, "HBaseLookupProcessor", 600000L);
      }

      return issues;
   }

   public void process(Batch batch, BatchMaker batchMaker) throws StageException {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      } else {
         if (this.conf.mode == LookupMode.BATCH) {
            this.doBatchLookup(batch, batchMaker);
         } else {
            if (this.conf.mode != LookupMode.RECORD) {
               throw new IllegalArgumentException(Utils.format("Unrecognized lookup mode: '{}'", new Object[]{this.conf.mode}));
            }

            this.doRecordLookup(batch, batchMaker);
         }

      }
   }

   public void destroy() {
      super.destroy();
      if (this.store != null) {
         try {
            this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               this.store.close();
               return null;
            });
         } catch (InterruptedException | IOException var2) {
            LOG.warn("Unexpected exception", var2);
            throw new RuntimeException(var2);
         }
      }

   }

   private void doRecordLookup(Batch batch, BatchMaker batchMaker) throws StageException {
      Record record;
      for(Iterator records = batch.getRecords(); records.hasNext(); batchMaker.addRecord(record, new String[0])) {
         record = (Record)records.next();
         ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(elVars, record);

         try {
            Iterator var6 = this.conf.lookups.iterator();

            while(var6.hasNext()) {
               HBaseLookupParameterConfig parameter = (HBaseLookupParameterConfig)var6.next();
               Pair key = this.getKey(record, parameter);
               if (!((String)key.getKey()).trim().isEmpty()) {
                  Optional value = (Optional)this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
                     return (Optional)this.cache.getUnchecked(key);
                  });
                  this.updateRecord(record, parameter, key, value);
               } else {
                  this.handleEmptyKey(record, key);
               }
            }
         } catch (JSONException | ELEvalException var10) {
            LOG.error(Errors.HBASE_38.getMessage(), var10.toString(), var10);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HBASE_38, new Object[]{var10.toString()}));
         } catch (InterruptedException | UncheckedExecutionException | IOException var11) {
            AbstractHBaseConnectionHelper.handleHBaseException(var11, ImmutableList.of(record).iterator(), this.errorRecordHandler);
         }
      }

   }

   private void doBatchLookup(Batch batch, BatchMaker batchMaker) throws StageException {
      Iterator records = batch.getRecords();
      Set keys = this.getKeyColumnListMap(batch);

      Record record;
      try {
         Map values = (Map)this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
            return this.cache.getAll(keys);
         });

         while(records.hasNext()) {
            record = (Record)records.next();
            Iterator var7 = this.conf.lookups.iterator();

            while(var7.hasNext()) {
               HBaseLookupParameterConfig parameter = (HBaseLookupParameterConfig)var7.next();
               Pair key = this.getKey(record, parameter);
               if (!((String)key.getKey()).trim().isEmpty()) {
                  Optional value = (Optional)values.get(key);
                  this.updateRecord(record, parameter, key, value);
               } else {
                  this.handleEmptyKey(record, key);
               }
            }

            batchMaker.addRecord(record, new String[0]);
         }
      } catch (JSONException | ELEvalException var11) {
         Exception e1 = var11;
         records = batch.getRecords();

         while(records.hasNext()) {
            record = (Record)records.next();
            LOG.error(Errors.HBASE_38.getMessage(), e1.toString(), e1);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HBASE_38, new Object[]{e1.toString()}));
         }
      } catch (InterruptedException | UndeclaredThrowableException | IOException var12) {
         AbstractHBaseConnectionHelper.handleHBaseException(var12, records, this.errorRecordHandler);
      }

   }

   private void handleEmptyKey(Record record, Pair key) throws StageException {
      if (this.conf.ignoreMissingFieldPath) {
         LOG.debug(Errors.HBASE_41.getMessage(), new Object[]{record, key.getKey(), ((HBaseColumn)key.getValue()).getQualifiedName(), ((HBaseColumn)key.getValue()).getTimestamp().orElse(-1L)});
      } else {
         LOG.error(Errors.HBASE_41.getMessage(), new Object[]{record, key.getKey(), ((HBaseColumn)key.getValue()).getQualifiedName(), ((HBaseColumn)key.getValue()).getTimestamp().orElse(-1L)});
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HBASE_41, new Object[]{record, key.getKey(), ((HBaseColumn)key.getValue()).getQualifiedName(), ((HBaseColumn)key.getValue()).getTimestamp().orElse(-1L)}));
      }

   }

   private Set getKeyColumnListMap(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      Set keyList = new HashSet();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         Iterator var5 = this.conf.lookups.iterator();

         while(var5.hasNext()) {
            HBaseLookupParameterConfig parameters = (HBaseLookupParameterConfig)var5.next();
            Pair key = this.getKey(record, parameters);
            if (!((String)key.getKey()).trim().isEmpty()) {
               keyList.add(key);
            } else {
               LOG.debug("No key on Record '{}' with key:'{}', column:'{}', timestamp:'{}'", new Object[]{record, key.getKey(), ((HBaseColumn)key.getValue()).getQualifiedName(), ((HBaseColumn)key.getValue()).getTimestamp().orElse(-1L)});
            }
         }
      }

      return keyList;
   }

   private Pair getKey(Record record, HBaseLookupParameterConfig config) throws ELEvalException {
      if (config.rowExpr.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Empty lookup Key Expression", new Object[0]));
      } else {
         ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(elVars, record);
         String rowKey = (String)this.keyExprEval.eval(elVars, config.rowExpr, String.class);
         String column = (String)this.columnExprEval.eval(elVars, config.columnExpr, String.class);
         Date timestamp = (Date)this.timestampExprEval.eval(elVars, config.timestampExpr, Date.class);
         HBaseColumn hBaseColumn = this.hbaseConnectionHelper.getColumn(column);
         if (timestamp != null) {
            hBaseColumn.setTimestamp(timestamp.getTime());
         }

         return Pair.of(rowKey, hBaseColumn);
      }
   }

   private void updateRecord(Record record, HBaseLookupParameterConfig parameter, Pair key, Optional value) throws JSONException {
      if (value != null && value.isPresent()) {
         if (parameter.columnExpr.isEmpty()) {
            JSONObject json = new JSONObject((String)value.get());
            Iterator iter = json.keys();
            Map columnMap = new HashMap();

            while(iter.hasNext()) {
               String columnName = (String)iter.next();
               String columnValue = json.get(columnName).toString();
               columnMap.put(columnName, Field.create(columnValue));
            }

            record.set(parameter.outputFieldPath, Field.create(columnMap));
         } else {
            record.set(parameter.outputFieldPath, Field.create((String)value.get()));
         }

      } else {
         LOG.debug("No value found on Record '{}' with key:'{}', column:'{}', timestamp:'{}'", new Object[]{record, key.getKey(), ((HBaseColumn)key.getValue()).getQualifiedName(), ((HBaseColumn)key.getValue()).getTimestamp().orElse(-1L)});
      }
   }
}
