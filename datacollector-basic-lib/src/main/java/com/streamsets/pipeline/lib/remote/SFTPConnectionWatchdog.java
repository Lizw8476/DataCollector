package com.streamsets.pipeline.lib.remote;

import java.io.IOException;
import java.lang.Thread.State;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SFTPConnectionWatchdog {
   private final long maxConnectionInactivity;
   private final ConnectionResetFunction connectionResetFunction;
   private final ConnectionCloseFunction connectionCloseFunction;
   private SFTPConnectionWatchdogThread watchdogThread;

   protected SFTPConnectionWatchdog(ConnectionResetFunction connectionResetFunction, ConnectionCloseFunction connectionCloseFunction, long maxConnectionInactivity) throws IOException {
      this.connectionResetFunction = connectionResetFunction;
      this.connectionCloseFunction = connectionCloseFunction;
      this.maxConnectionInactivity = TimeUnit.SECONDS.toMillis(maxConnectionInactivity);
      this.watchdogThread = this.spawnThread();
   }

   protected void interrupt() {
      if (this.watchdogThread != null && !this.watchdogThread.isInterrupted()) {
         this.watchdogThread.interrupt();
      }

   }

   protected void tick() {
      this.watchdogThread.tick();
   }

   protected void resetThread() {
      if (this.watchdogThread != null) {
         this.watchdogThread.interrupt();
      }

      this.watchdogThread = this.spawnThread();
   }

   private SFTPConnectionWatchdogThread spawnThread() {
      return new SFTPConnectionWatchdogThread(this.connectionResetFunction, this.connectionCloseFunction, this.maxConnectionInactivity);
   }

   protected void start() {
      this.tick();
      this.watchdogThread.start();
   }

   protected boolean isStarted() {
      return this.watchdogThread != null && this.watchdogThread.isStarted();
   }

   @FunctionalInterface
   protected interface ConnectionResetFunction {
      void apply() throws IOException;
   }

   @FunctionalInterface
   protected interface ConnectionCloseFunction {
      void apply();
   }

   private static class SFTPConnectionWatchdogThread extends Thread {
      private static final Logger LOG = LoggerFactory.getLogger(SFTPConnectionWatchdogThread.class);
      private static final long SLEEP_TIME_MILLISECONDS = 30000L;
      private final ConnectionResetFunction connectionResetFunction;
      private final ConnectionCloseFunction connectionCloseFunction;
      private final long maxConnectionInactivity;
      private final AtomicLong lastUpdated;
      private final long sleepTime;

      protected SFTPConnectionWatchdogThread(ConnectionResetFunction connectionResetFunction, ConnectionCloseFunction connectionCloseFunction, long maxConnectionInactivity) {
         this.connectionResetFunction = connectionResetFunction;
         this.connectionCloseFunction = connectionCloseFunction;
         this.maxConnectionInactivity = maxConnectionInactivity;
         this.sleepTime = Math.min(maxConnectionInactivity, 30000L);
         this.lastUpdated = new AtomicLong(System.currentTimeMillis());
         this.tick();
      }

      protected boolean isStarted() {
         return this.getState() != State.NEW;
      }

      protected void tick() {
         this.lastUpdated.set(System.currentTimeMillis());
      }

      private void closeConnections() {
         this.connectionCloseFunction.apply();
      }

      private void resetConnections() throws IOException {
         this.connectionResetFunction.apply();
      }

      public void run() {
         boolean interrupted = false;
         this.tick();

         while(!interrupted) {
            try {
               LOG.debug("Sleeping for {} milliseconds", 30000L);
               TimeUnit.SECONDS.sleep(this.sleepTime);
               long inactivityMilliseconds = System.currentTimeMillis() - this.lastUpdated.get();
               if (this.maxConnectionInactivity > 0L && inactivityMilliseconds > this.maxConnectionInactivity) {
                  LOG.debug("Connection timed out after {} milliseconds. Attempting reset by watchdog thread.", inactivityMilliseconds);

                  try {
                     this.closeConnections();
                     this.resetConnections();
                     this.tick();
                  } catch (IOException var5) {
                     LOG.debug("Error while running reconnection function: ", var5);
                  }
               }
            } catch (InterruptedException var6) {
               LOG.debug("Stopping watcher due to interruption: ", var6);
               interrupted = true;
            }
         }

         this.closeConnections();
      }
   }
}
