package com.streamsets.pipeline.stage.destination.redis;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.exceptions.JedisConnectionException;
import redis.clients.jedis.exceptions.JedisException;

public class RedisTarget extends BaseTarget {
   private ErrorRecordHandler errorRecordHandler;
   private DataGeneratorFactory generatorFactory;
   private JedisPool pool;
   private Jedis jedis;
   private static final Logger LOG = LoggerFactory.getLogger(RedisTarget.class);
   private final RedisTargetConfig conf;
   private int retries;
   private final int MILLIS = 1000;

   public RedisTarget(RedisTargetConfig conf) {
      this.conf = conf;
   }

   public List init() {
      List issues = super.init();

      while(this.retries <= this.conf.maxRetries) {
         try {
            this.getRedisConnection();
            break;
         } catch (JedisConnectionException var17) {
            ++this.retries;
            if (this.retries >= this.conf.maxRetries) {
               LOG.error(Errors.REDIS_01.getMessage(), var17.toString());
               issues.add(((Target.Context)this.getContext()).createConfigIssue("REDIS", "conf.connection.uri.", Errors.REDIS_01, new Object[]{this.conf.connection.uri, var17.toString()}));
               break;
            }
         } catch (JedisException var18) {
            LOG.error(Errors.REDIS_01.getMessage(), var18.toString());
            issues.add(((Target.Context)this.getContext()).createConfigIssue("REDIS", "conf.connection.uri", Errors.REDIS_01, new Object[]{this.conf.connection.uri, var18.toString()}));
            break;
         } catch (IllegalArgumentException var19) {
            LOG.error(Errors.REDIS_02.getMessage(), var19.toString());
            issues.add(((Target.Context)this.getContext()).createConfigIssue("REDIS", "conf.connection.uri", Errors.REDIS_02, new Object[]{this.conf.connection.uri, var19.toString()}));
            break;
         } finally {
            try {
               if (this.pool != null) {
                  this.pool.close();
               }
            } catch (JedisException var16) {
            }

         }
      }

      if (this.conf.mode == ModeType.BATCH) {
         if (this.conf.redisFieldMapping.isEmpty()) {
            LOG.error(Errors.REDIS_04.getMessage(), "conf.redisFieldMapping is required for Batch Mode");
            issues.add(((Target.Context)this.getContext()).createConfigIssue("REDIS", "conf.redisFieldMapping", Errors.REDIS_04, new Object[]{this.conf.redisFieldMapping, Errors.REDIS_04.getMessage()}));
         }
      } else if (this.conf.mode == ModeType.PUBLISH) {
         if (this.conf.channel.isEmpty()) {
            LOG.error(Errors.REDIS_04.getMessage(), "conf.channel is required for Publish Mode");
            issues.add(((Target.Context)this.getContext()).createConfigIssue("REDIS", "conf.channel", Errors.REDIS_03, new Object[]{this.conf.channel, Errors.REDIS_03.getMessage()}));
         }

         this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.REDIS.name(), "conf.RedisTargetConfig.", issues);
      }

      if (issues.isEmpty()) {
         this.generatorFactory = this.conf.dataFormatConfig.getDataGeneratorFactory();
         this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      if (batch.getRecords().hasNext()) {
         if (this.conf.mode == ModeType.BATCH) {
            this.doBatch(batch);
         } else if (this.conf.mode == ModeType.PUBLISH) {
            this.doPublish(batch);
         }

      }
   }

   public void destroy() {
      if (this.jedis != null) {
         this.jedis.close();
      }

      if (this.pool != null) {
         this.pool.close();
      }

      super.destroy();
   }

   private void getRedisConnection() {
      JedisPoolConfig poolConfig = new JedisPoolConfig();
      this.pool = new JedisPool(poolConfig, URI.create(this.conf.connection.uri), this.conf.connectionTimeout * 1000);
      String userInfo = URI.create(this.conf.connection.uri).getUserInfo();
      this.jedis = this.pool.getResource();
      if (userInfo != null && userInfo.split(":", 2).length > 0) {
         this.jedis.clientSetname(userInfo.split(":", 2)[0]);
      }

      this.jedis.ping();
   }

   private int getOperationFromHeader(Record record) {
      String op = record.getHeader().getAttribute("sdc.operation.type");
      if (StringUtils.isEmpty(op)) {
         return 5;
      } else {
         int opCode;
         try {
            opCode = Integer.parseInt(op);
         } catch (Exception var5) {
            opCode = 5;
         }

         return opCode;
      }
   }

   private String getDeleteKey(Record record, RedisFieldMappingConfig parameters) {
      return record.has(parameters.keyExpr) ? record.get(parameters.keyExpr).getValueAsString() : null;
   }

   private void doDeleteRecord(Record record, List tempRecords, Pipeline pipeline, String key) throws StageException {
      if (!StringUtils.isEmpty(key)) {
         pipeline.del(key);
         tempRecords.add(new ErrorRecord(record, "Delete", key, ""));
      } else {
         LOG.error(Errors.REDIS_09.getMessage(), key);
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_09, new Object[0]));
      }

   }

   private void doBatch(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      List tempRecord = new ArrayList();

      try {
         Pipeline p = this.jedis.pipelined();

         label74:
         while(records.hasNext()) {
            Record record = (Record)records.next();
            Iterator var6 = this.conf.redisFieldMapping.iterator();

            while(true) {
               while(true) {
                  if (!var6.hasNext()) {
                     continue label74;
                  }

                  RedisFieldMappingConfig parameters = (RedisFieldMappingConfig)var6.next();
                  String key = null;
                  if (2 == this.getOperationFromHeader(record)) {
                     key = this.getDeleteKey(record, parameters);
                     this.doDeleteRecord(record, tempRecord, p, key);
                  } else {
                     if (record.has(parameters.keyExpr)) {
                        key = record.get(parameters.keyExpr).getValueAsString();
                     }

                     Field value = record.get(parameters.valExpr);
                     if (key != null && value != null) {
                        switch (parameters.dataType) {
                           case STRING:
                              this.doUpsertString(record, tempRecord, p, key, value);
                              break;
                           case LIST:
                              this.doUpsertList(record, tempRecord, p, key, value);
                              break;
                           case SET:
                              this.doUpsertSet(record, tempRecord, p, key, value);
                              break;
                           case HASH:
                              this.doUpsertHash(record, tempRecord, p, key, value);
                              break;
                           default:
                              LOG.error(Errors.REDIS_05.getMessage(), parameters.dataType);
                              this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_05, new Object[]{parameters.dataType}));
                        }
                     } else {
                        LOG.warn(Errors.REDIS_07.getMessage(), new Object[]{parameters.keyExpr, parameters.valExpr, record});
                     }

                     if (parameters.ttl > 0) {
                        p.expire(key, parameters.ttl);
                     }
                  }
               }
            }
         }

         List results = p.syncAndReturnAll();
         int index = 0;

         for(Iterator var13 = results.iterator(); var13.hasNext(); ++index) {
            Object result = var13.next();
            if (!"OK".equals(result) && !Long.class.equals(result == null ? null : result.getClass())) {
               LOG.error(Errors.REDIS_03.getMessage(), new Object[]{((ErrorRecord)tempRecord.get(index)).operation, ((ErrorRecord)tempRecord.get(index)).key, ((ErrorRecord)tempRecord.get(index)).value});
               this.errorRecordHandler.onError(new OnRecordErrorException(((ErrorRecord)tempRecord.get(index)).record, Errors.REDIS_03, new Object[]{((ErrorRecord)tempRecord.get(index)).operation, ((ErrorRecord)tempRecord.get(index)).key, ((ErrorRecord)tempRecord.get(index)).value, result.toString()}));
            }
         }

         this.retries = 0;
      } catch (JedisException var10) {
         this.handleException(var10, batch, tempRecord);
      }

   }

   private void handleException(JedisException ex, Batch batch, List tempRecord) throws StageException {
      if (ex instanceof JedisConnectionException) {
         if (this.retries >= this.conf.maxRetries) {
            throw new StageException(Errors.REDIS_08, new Object[]{ex.toString(), ex});
         }

         ++this.retries;
         LOG.debug("Redis connection retry: " + this.retries);

         try {
            LOG.trace("Sleeping for: {}", this.conf.connectionTimeout * 1000);
            ThreadUtil.sleep((long)(this.conf.connectionTimeout * 1000));
            this.getRedisConnection();
         } catch (JedisException var7) {
         }

         this.doBatch(batch);
      } else {
         Iterator var4 = tempRecord.iterator();

         while(var4.hasNext()) {
            ErrorRecord errorRecord = (ErrorRecord)var4.next();
            Record record = errorRecord.record;
            LOG.error(Errors.REDIS_08.getMessage(), ex.toString(), ex);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_08, new Object[]{ex.toString(), ex}));
         }
      }

   }

   private void doUpsertString(Record record, List tempRecords, Pipeline pipeline, String key, Field value) throws StageException {
      if (value != null && value.getType() == Type.STRING) {
         String val = value.getValueAsString();
         pipeline.set(key, val);
         tempRecords.add(new ErrorRecord(record, "String", key, val));
      } else {
         LOG.error(Errors.REDIS_04.getMessage(), value.getType(), " value should be String");
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_04, new Object[]{value.getType(), "value should be String"}));
      }

   }

   private void doUpsertList(Record record, List tempRecords, Pipeline pipeline, String key, Field value) throws StageException {
      if (value != null && value.getType() == Type.LIST) {
         List values = value.getValueAsList();
         Iterator var7 = values.iterator();

         while(var7.hasNext()) {
            Field element = (Field)var7.next();
            if (element != null) {
               String val = element.getValueAsString();
               pipeline.lpush(key, new String[]{val});
               tempRecords.add(new ErrorRecord(record, "List", key, val));
            }
         }
      } else {
         LOG.error(Errors.REDIS_04.getMessage(), value.getType(), "value should be List");
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_04, new Object[]{value.getType(), "value should be List"}));
      }

   }

   private void doUpsertSet(Record record, List tempRecords, Pipeline pipeline, String key, Field value) throws StageException {
      if (value != null && value.getType() == Type.LIST) {
         List values = value.getValueAsList();
         Iterator var7 = values.iterator();

         while(var7.hasNext()) {
            Field element = (Field)var7.next();
            if (element != null) {
               String val = element.getValueAsString();
               pipeline.sadd(key, new String[]{val});
               tempRecords.add(new ErrorRecord(record, "Set", key, val));
            }
         }
      } else {
         LOG.error(Errors.REDIS_04.getMessage(), value.getType(), "value should be List");
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_04, new Object[]{value.getType(), "value should be List"}));
      }

   }

   private void doUpsertHash(Record record, List tempRecords, Pipeline pipeline, String key, Field value) throws StageException {
      if (value != null && value.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
         Map values = value.getValueAsMap();
         Iterator var7 = values.entrySet().iterator();

         while(var7.hasNext()) {
            Map.Entry entry = (Map.Entry)var7.next();
            String fieldName = (String)entry.getKey();
            String val = ((Field)entry.getValue()).getValueAsString();
            pipeline.hset(key, fieldName, val);
            tempRecords.add(new ErrorRecord(record, "Hash", key, val));
         }
      } else {
         LOG.error(Errors.REDIS_04.getMessage(), value.getType(), "value should be Map");
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_04, new Object[]{value.getType(), "value should be Map"}));
      }

   }

   private void doPublish(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      ByteArrayOutputStream baos = new ByteArrayOutputStream();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         baos.reset();

         try {
            DataGenerator generator = this.generatorFactory.getGenerator(baos);
            generator.write(record);
            generator.close();
            Iterator var6 = this.conf.channel.iterator();

            while(var6.hasNext()) {
               String channel = (String)var6.next();
               this.jedis.publish(channel, baos.toString());
            }
         } catch (JedisConnectionException var8) {
            throw new StageException(Errors.REDIS_06, new Object[]{var8.toString(), var8});
         } catch (IOException var9) {
            LOG.error(Errors.REDIS_04.getMessage(), this.conf.dataFormat.getLabel(), record);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REDIS_04, new Object[]{this.conf.dataFormat.getLabel(), record}));
         }
      }

   }

   private static class ErrorRecord {
      private final Record record;
      private final String key;
      private final Object value;
      private final String operation;

      private ErrorRecord(Record record, String operation, String key, Object value) {
         this.record = record;
         this.operation = operation;
         this.key = key;
         this.value = value;
      }

      // $FF: synthetic method
      ErrorRecord(Record x0, String x1, String x2, Object x3, Object x4) {
         this(x0, x1, x2, x3);
      }
   }
}
