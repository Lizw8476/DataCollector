package com.streamsets.pipeline.stage.origin.redis;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;

public abstract class BaseRedisSource extends BaseSource {
   protected static final Logger LOG = LoggerFactory.getLogger(BaseRedisSource.class);
   protected final RedisOriginConfigBean conf;
   protected DataParserFactory parserFactory;
   protected Jedis redisClient;
   private ErrorRecordHandler errorRecordHandler;

   public BaseRedisSource(RedisOriginConfigBean redisOriginConfigBean) {
      this.conf = redisOriginConfigBean;
   }

   protected List init() {
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      List issues = new ArrayList();
      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.REDIS.name(), "dataFormatConfig.", issues);
      this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
      return issues;
   }

   protected List processRedisMessage(String messageId, String payload) throws StageException {
      List records = new ArrayList();

      try {
         DataParser parser = this.parserFactory.getParser(messageId, payload);

         try {
            for(Record record = parser.parse(); record != null; record = parser.parse()) {
               records.add(record);
            }
         } catch (Throwable var8) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (parser != null) {
            parser.close();
         }
      } catch (DataParserException | IOException var9) {
         this.errorRecordHandler.onError(new OnRecordErrorException(Errors.REDIS_03, new Object[]{messageId, var9.toString(), var9}));
      }

      return records;
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      if (null != this.redisClient) {
         this.redisClient.disconnect();
         this.redisClient.close();
         this.redisClient = null;
      }

      super.destroy();
   }

   protected boolean createRedisClient(List issues) {
      boolean isOk = true;
      if (null == this.redisClient) {
         try {
            this.redisClient = new Jedis(URI.create(this.conf.connection.uri), this.conf.connectionTimeout * 1000);
         } catch (Exception var4) {
            LOG.error("Can't create redis client", var4);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.REDIS.name(), "conf.connection.uri", Errors.REDIS_01, new Object[]{this.conf.connection.uri, var4.toString()}));
            isOk = false;
         }
      }

      return isOk;
   }
}
