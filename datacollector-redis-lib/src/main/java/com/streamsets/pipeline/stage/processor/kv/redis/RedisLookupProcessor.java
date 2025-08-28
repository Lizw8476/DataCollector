package com.streamsets.pipeline.stage.processor.kv.redis;

import com.google.common.base.Optional;
import com.google.common.cache.LoadingCache;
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
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.kv.LookupMode;
import com.streamsets.pipeline.stage.processor.kv.LookupUtils;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.exceptions.JedisException;

public class RedisLookupProcessor extends BaseProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(RedisLookupProcessor.class);
   private final RedisLookupConfig conf;
   private ErrorRecordHandler error;
   private ELEval keyExprEval;
   private LoadingCache cache;
   private RedisStore store;
   private CacheCleaner cacheCleaner;

   public RedisLookupProcessor(RedisLookupConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      JedisPoolConfig poolConfig = new JedisPoolConfig();
      JedisPool pool = null;

      try {
         pool = new JedisPool(poolConfig, URI.create(this.conf.connection.uri), this.conf.connectionTimeout * 1000);
         Jedis jedis = pool.getResource();
         jedis.ping();
         jedis.close();
      } catch (JedisException var15) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue("REDIS", "conf.connection.uri", Errors.REDIS_LOOKUP_01, new Object[]{this.conf.connection.uri, var15.toString()}));
      } catch (IllegalArgumentException var16) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue("REDIS", "conf.connection.uri", Errors.REDIS_LOOKUP_02, new Object[]{this.conf.connection.uri, var16.toString()}));
      } finally {
         try {
            if (pool != null) {
               pool.close();
            }
         } catch (JedisException var14) {
         }

      }

      if (issues.isEmpty()) {
         this.error = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
         this.keyExprEval = ((Processor.Context)this.getContext()).createELEval("keyExpr");
         this.store = new RedisStore(this.conf);
         this.cache = LookupUtils.buildCache(this.store, this.conf.cache);
         this.cacheCleaner = new CacheCleaner(this.cache, "RedisLookupProcessor", 600000L);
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
         RedisLookupParameterConfig parameters = (RedisLookupParameterConfig)var3.next();

         try {
            String key = (String)this.keyExprEval.eval(elVars, parameters.keyExpr, String.class);
            Pair pair = Pair.of(key, parameters.dataType);
            LookupValue value = (LookupValue)this.cache.getUnchecked(pair);
            this.updateRecord(value, parameters.outputFieldPath, record);
         } catch (ELEvalException var8) {
            LOG.error(Errors.LOOKUP_01.getMessage(), parameters.keyExpr, var8);
            this.error.onError(new OnRecordErrorException(record, Errors.LOOKUP_01, new Object[]{parameters.keyExpr}));
         } catch (UncheckedExecutionException var9) {
            LOG.error(var9.getMessage(), new Object[]{this.keyExprEval.eval(elVars, parameters.keyExpr, String.class), parameters.dataType, var9});
            this.error.onError(new OnRecordErrorException(record, Errors.REDIS_LOOKUP_03, new Object[]{var9.getMessage(), this.keyExprEval.eval(elVars, parameters.keyExpr, String.class), parameters.dataType}));
         }
      }

   }

   private void doBatchLookup(Batch batch, BatchMaker batchMaker) throws StageException {
      Iterator records;
      Record record;
      try {
         List mapList = this.getMap(batch);
         Set keys = this.getKeys(mapList);
         Map values = this.cache.getAll(keys);
         records = batch.getRecords();

         for(int index = 0; records.hasNext(); ++index) {
            //Record record = (Record)records.next();
            record = (Record)records.next();
            Map map = (Map)mapList.get(index);
            Iterator var10 = this.conf.lookups.iterator();

            while(var10.hasNext()) {
               RedisLookupParameterConfig parameters = (RedisLookupParameterConfig)var10.next();
               Pair key = (Pair)map.get(parameters.outputFieldPath);
               LookupValue value = (LookupValue)values.get(key);
               this.updateRecord(value, parameters.outputFieldPath, record);
            }

            batchMaker.addRecord(record, new String[0]);
         }
      } catch (ELEvalException var14) {
         ELEvalException e = var14;
         LOG.error("Failed to fetch values from cache: {}", var14.toString(), var14);
         records = batch.getRecords();

         while(records.hasNext()) {
            record = (Record)records.next();
            this.error.onError(new OnRecordErrorException(record, Errors.LOOKUP_01, new Object[]{e.toString()}));
         }
      } catch (ExecutionException var15) {
         ExecutionException e = var15;
         LOG.error("Failed to fetch values from cache: {}", var15.toString(), var15);
         records = batch.getRecords();

         while(records.hasNext()) {
            record = (Record)records.next();
            this.error.onError(new OnRecordErrorException(record, Errors.LOOKUP_02, new Object[]{e.toString()}));
         }
      }

   }

   private void updateRecord(LookupValue value, String outputFieldPath, Record record) throws StageException {
      ArrayList field;
      switch (value.getType()) {
         case STRING:
            Optional string = Optional.fromNullable((String)value.getValue());
            if (Optional.fromNullable(value.getValue()).isPresent()) {
               record.set(outputFieldPath, Field.create((String)string.get()));
            }
            break;
         case LIST:
            field = new ArrayList();
            List list = (List)value.getValue();
            if (!list.isEmpty()) {
               Iterator var12 = list.iterator();

               while(var12.hasNext()) {
                  String element = (String)var12.next();
                  field.add(Field.create(element));
               }

               record.set(outputFieldPath, Field.create(field));
            }
            break;
         case HASH:
            Map fieldMap = new HashMap();
            HashMap map = (HashMap)value.getValue();
            if (!map.isEmpty()) {
               Iterator var14 = map.entrySet().iterator();

               while(var14.hasNext()) {
                  Map.Entry entry = (Map.Entry)var14.next();
                  fieldMap.put((String)entry.getKey(), Field.create((String)entry.getValue()));
               }

               record.set(outputFieldPath, Field.create(fieldMap));
            }
            break;
         case SET:
            field = new ArrayList();
            Set set = (Set)value.getValue();
            if (!set.isEmpty()) {
               Iterator var10 = set.iterator();

               while(var10.hasNext()) {
                  String element = (String)var10.next();
                  field.add(Field.create(element));
               }

               record.set(outputFieldPath, Field.create(field));
            }
            break;
         default:
            LOG.error(Errors.REDIS_LOOKUP_04.getMessage(), value.getType().getLabel(), record.getHeader().getSourceId());
            throw new StageException(Errors.REDIS_LOOKUP_04, new Object[]{value.getType().getLabel(), record.getHeader().getSourceId()});
      }

   }

   private List getMap(Batch batch) throws ELEvalException {
      List list = new ArrayList();
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(elVars, record);
         Map keys = new HashMap();
         Iterator var7 = this.conf.lookups.iterator();

         while(var7.hasNext()) {
            RedisLookupParameterConfig parameters = (RedisLookupParameterConfig)var7.next();
            Pair pair = Pair.of((String)this.keyExprEval.eval(elVars, parameters.keyExpr, String.class), parameters.dataType);
            keys.put(parameters.outputFieldPath, pair);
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
