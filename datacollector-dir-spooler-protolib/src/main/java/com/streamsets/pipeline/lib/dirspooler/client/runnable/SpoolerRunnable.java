package com.streamsets.pipeline.lib.dirspooler.client.runnable;

import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClient;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpoolerRunnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(SpoolerRunnable.class);
   private final int runnerId;
   private final ClientAccessor accessor;
   private final SpoolerClient spooler;

   public SpoolerRunnable(int threadNumber, ClientAccessor accessor, SpoolerClient spooler) {
      this.runnerId = threadNumber;
      this.accessor = accessor;
      this.spooler = spooler;
   }

   public void run() {
      String oldThreadName = Thread.currentThread().getName();
      Thread.currentThread().setName("Spooler Client Runner - " + this.runnerId);

      try {
         this.accessor.spool(this.spooler);
      } catch (Exception var6) {
         LOG.error("Exception attempting to discover items in '{}' with prefix '{}'. Exception was: {}", new Object[]{this.accessor.getClientLocation(), this.accessor.getCommonPrefix(), var6.getMessage(), var6});
      } finally {
         Thread.currentThread().setName(oldThreadName);
      }

   }
}
