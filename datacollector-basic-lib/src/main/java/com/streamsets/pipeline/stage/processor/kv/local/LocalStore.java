package com.streamsets.pipeline.stage.processor.kv.local;

import com.google.common.base.Optional;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class LocalStore {
   private final LocalLookupConfig conf;

   public LocalStore(LocalLookupConfig conf) {
      this.conf = conf;
   }

   public Optional get(String key) {
      return Optional.fromNullable((String)this.conf.values.get(key));
   }

   public Map get(Collection keys) {
      Map values = new HashMap();
      Iterator var3 = keys.iterator();

      while(var3.hasNext()) {
         String key = (String)var3.next();
         values.put(key, Optional.fromNullable((String)this.conf.values.get(key)));
      }

      return values;
   }

   public void put(String key, String value) {
      this.conf.values.put(key, value);
   }

   public void putAll(Map entries) {
      this.conf.values.putAll(entries);
   }

   public void close() throws Exception {
   }
}
