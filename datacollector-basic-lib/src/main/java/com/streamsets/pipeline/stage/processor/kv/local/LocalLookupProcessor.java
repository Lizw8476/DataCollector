package com.streamsets.pipeline.stage.processor.kv.local;

import com.google.common.base.Optional;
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
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.kv.Errors;
import com.streamsets.pipeline.stage.processor.kv.LookupMode;
import com.streamsets.pipeline.stage.processor.kv.LookupParameterConfig;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocalLookupProcessor extends BaseProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(LocalLookupProcessor.class);
   private final LocalLookupConfig conf;
   private ErrorRecordHandler error;
   private ELEval keyExprEval;
   protected LocalStore store;

   public LocalLookupProcessor(LocalLookupConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      if (this.conf.values.isEmpty()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.LOCAL.name(), this.conf.values.toString(), Errors.LOOKUP_03, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.error = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
         this.keyExprEval = ((Processor.Context)this.getContext()).createELEval("keyExpr");
         this.store = this.conf.createStore();
      }

      return issues;
   }

   public void process(Batch batch, BatchMaker batchMaker) throws StageException {
      if (batch.getRecords().hasNext()) {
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

   private void doRecordLookup(Batch batch, BatchMaker batchMaker) throws StageException {
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         this.lookupValuesForRecord(record);
         batchMaker.addRecord(record, new String[0]);
      }

   }

   private void lookupValuesForRecord(Record record) throws StageException {
      ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
      RecordEL.setRecordInContext(elVars, record);
      Iterator var3 = this.conf.lookups.iterator();

      while(var3.hasNext()) {
         LookupParameterConfig parameters = (LookupParameterConfig)var3.next();

         try {
            String key = (String)this.keyExprEval.eval(elVars, parameters.keyExpr, String.class);
            Optional value = this.store.get(key);
            if (value.isPresent()) {
               record.set(parameters.outputFieldPath, Field.create((String)value.get()));
            }
         } catch (ELEvalException var7) {
            LOG.error(Errors.LOOKUP_01.getMessage(), parameters.keyExpr, var7);
            this.error.onError(new OnRecordErrorException(Errors.LOOKUP_01, new Object[]{parameters.keyExpr, record}));
         }
      }

   }

   private void doBatchLookup(Batch batch, BatchMaker batchMaker) throws StageException {
      List mapList = this.getMap(batch);
      Set keys = this.getKeys(mapList);

      Iterator records;
      Record record;
      try {
         Map values = this.store.get((Collection)keys);
         records = batch.getRecords();
         record = null;
         int index = 0;

         for(Map map = null; records.hasNext(); ++index) {
            record = (Record)records.next();
            map = (Map)mapList.get(index);
            Iterator var10 = this.conf.lookups.iterator();

            while(var10.hasNext()) {
               LookupParameterConfig parameters = (LookupParameterConfig)var10.next();
               String key = (String)map.get(parameters.outputFieldPath);
               Optional value = (Optional)values.get(key);
               if (value.isPresent()) {
                  record.set(parameters.outputFieldPath, Field.create((String)value.get()));
               }
            }

            batchMaker.addRecord(record, new String[0]);
         }

      } catch (Exception var14) {
         Exception e = var14;
         LOG.error("Failed to fetch values from cache: {}", var14.toString(), var14);
         records = batch.getRecords();

         while(records.hasNext()) {
            record = (Record)records.next();
            this.error.onError(new OnRecordErrorException(record, Errors.LOOKUP_02, new Object[]{e.toString()}));
         }

      }
   }

   private List getMap(Batch batch) throws StageException {
      List list = new ArrayList();
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(elVars, record);
         Map keys = new HashMap();
         Iterator var7 = this.conf.lookups.iterator();

         while(var7.hasNext()) {
            LookupParameterConfig parameters = (LookupParameterConfig)var7.next();

            try {
               keys.put(parameters.outputFieldPath, (String)this.keyExprEval.eval(elVars, parameters.keyExpr, String.class));
            } catch (ELEvalException var10) {
               LOG.error(Errors.LOOKUP_01.getMessage(), parameters.keyExpr, var10);
               this.error.onError(new OnRecordErrorException(Errors.LOOKUP_01, new Object[]{parameters.keyExpr, record}));
            }
         }

         list.add(keys);
      }

      return list;
   }

   private Set getKeys(List mapList) {
      Set keys = new HashSet();
      Iterator var3 = mapList.iterator();

      while(var3.hasNext()) {
         Map map = (Map)var3.next();
         keys.addAll(map.values());
      }

      return keys;
   }

   public void destroy() {
      super.destroy();
      if (this.store != null) {
         try {
            this.store.close();
         } catch (Exception var2) {
            LOG.error(var2.toString(), var2);
         }
      }

   }
}
