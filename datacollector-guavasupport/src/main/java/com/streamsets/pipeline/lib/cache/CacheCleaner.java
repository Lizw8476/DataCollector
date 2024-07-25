package com.streamsets.pipeline.lib.cache;

import com.google.common.cache.Cache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CacheCleaner {
   private static final Logger LOG = LoggerFactory.getLogger(CacheCleaner.class);
   private final Cache cache;
   private final long timeout;
   private final String name;
   private long lastCleanUp = 0L;

   public CacheCleaner(Cache cache, String name, long timeout) {
      this.cache = cache;
      this.timeout = timeout;
      this.name = name;
   }

   public void periodicCleanUp() {
      long timeNow = System.currentTimeMillis();
      if (this.lastCleanUp == 0L) {
         this.lastCleanUp = timeNow;
      } else if (timeNow - this.lastCleanUp > this.timeout) {
         long start = this.cache.stats().evictionCount();
         this.cache.cleanUp();
         long evicted = this.cache.stats().evictionCount() - start;
         if (evicted > 0L) {
            LOG.debug("Cleaned up the {} cache: {} entries evicted", this.name, evicted);
         }

         this.lastCleanUp = System.currentTimeMillis();
      }

   }
}
