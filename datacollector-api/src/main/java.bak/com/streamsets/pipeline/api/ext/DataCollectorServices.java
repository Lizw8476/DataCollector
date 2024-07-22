package com.streamsets.pipeline.api.ext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DataCollectorServices {
   private static final Map globals = new ConcurrentHashMap();
   private static final DataCollectorServices instance = new DataCollectorServices();

   private DataCollectorServices() {
   }

   public static DataCollectorServices instance() {
      return instance;
   }

   public Object get(String key) {
      return globals.get(key);
   }

   public Object put(String key, Object ref) {
      return globals.put(key, ref);
   }
}
