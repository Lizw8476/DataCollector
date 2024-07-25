package com.streamsets.pipeline.stage.processor.kv.redis;

import com.google.common.cache.CacheLoader;
import com.google.common.collect.Lists;
import com.streamsets.pipeline.lib.redis.DataType;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.tuple.Pair;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

public class RedisStore extends CacheLoader<Pair, LookupValue> {
   private final RedisLookupConfig conf;
   private final JedisPool pool;

   public RedisStore(RedisLookupConfig conf) {
      this.conf = conf;
      JedisPoolConfig poolConfig = new JedisPoolConfig();
      poolConfig.setBlockWhenExhausted(true);
      this.pool = new JedisPool(poolConfig, URI.create(conf.connection.uri), conf.connectionTimeout * 1000);
   }

   public LookupValue load(Pair key) throws Exception {
      return this.get(key);
   }

   public Map loadAll(Iterable keys) throws Exception {
      ArrayList keyList = Lists.newArrayList(keys);
      List values = this.get((List)keyList);
      Iterator keyIterator = keyList.iterator();
      Iterator valueIterator = values.iterator();
      Map result = new HashMap(keyList.size());

      while(keyIterator.hasNext() && valueIterator.hasNext()) {
         result.put((Pair)keyIterator.next(), (LookupValue)valueIterator.next());
      }

      return result;
   }

   public LookupValue get(Pair pair) {
      Jedis jedis = this.pool.getResource();
      DataType type = (DataType)pair.getRight();
      String key = (String)pair.getLeft();
      LookupValue values;
      switch (type) {
         case STRING:
            values = new LookupValue(jedis.get(key), type);
            break;
         case LIST:
            values = new LookupValue(jedis.lrange(key, 0L, jedis.llen(key)), type);
            break;
         case HASH:
            values = new LookupValue(jedis.hgetAll(key), type);
            break;
         case SET:
            values = new LookupValue(jedis.smembers(key), type);
            break;
         default:
            values = null;
      }

      jedis.close();
      return values;
   }

   public List get(List keys) {
      List result = new ArrayList();
      Iterator var3 = keys.iterator();

      while(var3.hasNext()) {
         Pair key = (Pair)var3.next();
         result.add(this.get(key));
      }

      return result;
   }

   public void put(String key, String value) {
      Jedis jedis = this.pool.getResource();
      jedis.set(key, value);
   }

   public void put(Pair key, LookupValue value) {
      Jedis jedis;
      jedis = this.pool.getResource();
      label27:
      switch ((DataType)key.getRight()) {
         case STRING:
            jedis.set((String)key.getLeft(), (String)value.getValue());
            break;
         case LIST:
            Iterator var7 = ((List)value.getValue()).iterator();

            while(true) {
               if (!var7.hasNext()) {
                  break label27;
               }

               String element = (String)var7.next();
               jedis.lpush((String)key.getLeft(), new String[]{element});
            }
         case HASH:
            Map map = (Map)value.getValue();
            jedis.hmset((String)key.getLeft(), map);
            break;
         case SET:
            Iterator var5 = ((Set)value.getValue()).iterator();

            while(true) {
               if (!var5.hasNext()) {
                  break label27;
               }

               String element = (String)var5.next();
               jedis.lpush((String)key.getLeft(), new String[]{element});
            }
         default:
            throw new IllegalStateException(Errors.REDIS_LOOKUP_04.getMessage());
      }

      jedis.close();
   }

   public void putAll(Map entries) {
      Jedis jedis = this.pool.getResource();
      jedis.mset(kvToList(entries));
      jedis.close();
   }

   public void close() throws Exception {
      this.pool.close();
   }

   private static String[] kvToList(Map kv) {
      String[] array = new String[kv.size() * 2];
      int i = 0;

      for(Iterator var3 = kv.entrySet().iterator(); var3.hasNext(); ++i) {
         Map.Entry entry = (Map.Entry)var3.next();
         array[2 * i] = (String)entry.getKey();
         array[2 * i + 1] = (String)entry.getValue();
      }

      return array;
   }
}
