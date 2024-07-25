package com.streamsets.pipeline.hbase.api.common.processor;

import com.google.common.base.Optional;
import com.google.common.cache.CacheLoader;
import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.json.JsonException;
import com.streamsets.pipeline.hbase.api.HBaseProcessor;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.hadoop.hbase.client.Get;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.util.Bytes;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseStore extends CacheLoader<Pair, Optional> {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseStore.class);
   private final HBaseProcessor hBaseProcessor;

   public HBaseStore(HBaseProcessor hBaseProcessor) throws Exception {
      this.hBaseProcessor = hBaseProcessor;

      try {
         hBaseProcessor.createTable();
      } catch (IOException var3) {
         LOG.debug("Got exception while reading batch from HBase", var3);
         throw new StageException(Errors.HBASE_36, new Object[]{var3});
      }
   }

   public void close() {
      this.hBaseProcessor.destroyTable();
   }

   public Optional load(Pair key) throws Exception {
      return this.get(key);
   }

   public Map loadAll(Iterable keys) throws Exception {
      ArrayList keyList = Lists.newArrayList(keys);
      List values = this.get((List)keyList);
      Iterator keyIterator = keyList.iterator();
      Iterator valueIterator = values.iterator();
      Map result = new HashMap(keyList.size());

      while(keyIterator.hasNext() && valueIterator.hasNext()) {
         result.put((Pair)keyIterator.next(), (Optional)valueIterator.next());
      }

      return result;
   }

   public Optional get(Pair key) throws Exception {
      if (((String)key.getKey()).isEmpty()) {
         return Optional.absent();
      } else {
         Get g = new Get(Bytes.toBytes((String)key.getKey()));
         HBaseColumn hBaseColumn = (HBaseColumn)key.getValue();
         if (hBaseColumn.getCf().isPresent() && hBaseColumn.getQualifier().isPresent()) {
            g.addColumn((byte[])hBaseColumn.getCf().get(), (byte[])hBaseColumn.getQualifier().get());
         }

         if (hBaseColumn.getTimestamp().isPresent()) {
            g.setTimeStamp(hBaseColumn.getTimestamp().getAsLong());
         }

         Result result = this.hBaseProcessor.get(g);
         String value = this.getValue(hBaseColumn, result);
         return Optional.fromNullable(value);
      }
   }

   public List get(List keys) throws Exception {
      ArrayList values = new ArrayList();
      List gets = new ArrayList();

      Get g;
      for(Iterator var4 = keys.iterator(); var4.hasNext(); gets.add(g)) {
         Pair key = (Pair)var4.next();
         g = new Get(Bytes.toBytes((String)key.getKey()));
         HBaseColumn hBaseColumn = (HBaseColumn)key.getValue();
         if (hBaseColumn.getCf().isPresent() && hBaseColumn.getQualifier().isPresent()) {
            g.addColumn((byte[])hBaseColumn.getCf().get(), (byte[])hBaseColumn.getQualifier().get());
         }

         if (hBaseColumn.getTimestamp().isPresent()) {
            g.setTimeStamp(hBaseColumn.getTimestamp().getAsLong());
         }
      }

      Result[] results = this.hBaseProcessor.get((List)gets);
      int index = 0;

      for(Iterator var13 = keys.iterator(); var13.hasNext(); ++index) {
         Pair key = (Pair)var13.next();
         Result result = results[index];
         HBaseColumn hBaseColumn = (HBaseColumn)key.getValue();
         String value = this.getValue(hBaseColumn, result);
         values.add(Optional.fromNullable(value));
      }

      return values;
   }

   private String getValue(HBaseColumn hBaseColumn, Result result) {
      String value = null;
      if (result.isEmpty()) {
         return value;
      } else {
         if (hBaseColumn.getCf().isPresent() && hBaseColumn.getQualifier().isPresent()) {
            value = Bytes.toString(result.getValue((byte[])hBaseColumn.getCf().get(), (byte[])hBaseColumn.getQualifier().get()));
         } else {
            Map columnMap = new HashMap();
            Iterator var5 = result.getMap().entrySet().iterator();

            while(var5.hasNext()) {
               Map.Entry entry = (Map.Entry)var5.next();
               String columnFamily = Bytes.toString((byte[])entry.getKey());
               Iterator var8 = ((NavigableMap)entry.getValue()).entrySet().iterator();

               while(var8.hasNext()) {
                  Map.Entry cells = (Map.Entry)var8.next();
                  String column = Bytes.toString((byte[])cells.getKey());
                  NavigableMap cell = (NavigableMap)cells.getValue();
                  Map.Entry v = cell.lastEntry();
                  String columnValue = Bytes.toString((byte[])v.getValue());
                  columnMap.put(columnFamily + ":" + column, columnValue);
               }
            }

            try {
               JSONObject json = new JSONObject(columnMap);
               value = json.toString();
            } catch (JSONException var14) {
               throw new JsonException("Unable to create jsonObject", var14);
            }
         }

         return value;
      }
   }
}
