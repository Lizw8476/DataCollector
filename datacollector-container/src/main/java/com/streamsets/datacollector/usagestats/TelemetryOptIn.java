package com.streamsets.datacollector.usagestats;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TelemetryOptIn {
   private static final Logger LOG = LoggerFactory.getLogger(TelemetryOptIn.class);
   static final String OPT_FILE = "opt-stats.json";
   static final String STATS_ACTIVE_KEY = "stats.active";
   static final String STATS_LAST_REPORT_KEY = "stats.lastReport";
   private final RuntimeInfo runtimeInfo;
   private final File optFile;
   private volatile boolean opted;
   private volatile boolean active;
   private volatile long lastReport;

   public TelemetryOptIn(RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
      this.optFile = new File(runtimeInfo.getDataDir(), "opt-stats.json");
   }

   @VisibleForTesting
   File getOptFile() {
      return this.optFile;
   }

   public void reset() {
      this.opted = false;
      this.active = false;

      try {
         if (this.optFile.exists() && this.optFile.delete()) {
            LOG.error("Could not delete opt-in status file. Assuming opt-out");
         }
      } catch (Exception var2) {
         LOG.error("Could not delete opt-in status file. Assuming opt-out. Error: {}", var2.getMessage(), var2);
      }

   }

   public void initClusterSlave() {
      this.opted = true;
      this.active = false;
   }

   public void init() {
      this.opted = this.optFile.exists();
      if (this.opted) {
         try {
            InputStream is = new FileInputStream(this.optFile);

            try {
               Map map = (Map)ObjectMapperFactory.get().readValue(is, Map.class);
               if (map == null) {
                  this.opted = false;
                  this.active = false;
                  LOG.warn("Stats collection opt-in not properly set, switching off and re-opting");
               } else {
                  if (map.containsKey("stats.active")) {
                     this.opted = true;
                     this.active = (Boolean)map.get("stats.active");
                  }

                  if (this.active && map.containsKey("stats.lastReport")) {
                     this.lastReport = ((Number)map.get("stats.lastReport")).longValue();
                  }
               }
            } catch (Throwable var5) {
               try {
                  is.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }

               throw var5;
            }

            is.close();
         } catch (IOException var6) {
            this.opted = false;
            this.active = false;
            LOG.warn("Stats collection opt-in error, switching off and re-opting. Error: {}", var6.getMessage(), var6);
         }
      }

   }

   public boolean isOpted() {
      return this.opted;
   }

   public boolean isActive() {
      return this.active;
   }

   @VisibleForTesting
   long getCurrentTimeMillis() {
      return System.currentTimeMillis();
   }

   public boolean optIn(boolean active) {
      if (this.runtimeInfo.isDefaultTelemetryOptIn() && !active) {
         LOG.error("Attempting to disable functional stats");
         throw new IllegalStateException("Cannot disable functional stats");
      } else {
         boolean changed = false;
         if (!this.isOpted() || this.isActive() != active) {
            LOG.info("Setting telemetry opt-in to '{}'", active);
            this.active = active;
            this.opted = true;
            this.updateOptInFile(active, -1L);
            changed = true;
         }

         return changed;
      }
   }

   public Runnable onTelemetryReporting() {
      return () -> {
         this.updateOptInFile(this.active, this.getCurrentTimeMillis());
      };
   }

   @VisibleForTesting
   void updateOptInFile(boolean active, long timeMillis) {
      try {
         OutputStream os = new FileOutputStream(this.optFile);

         try {
            ObjectMapperFactory.get().writeValue(os, ImmutableMap.of("stats.active", active, "stats.lastReport", timeMillis));
         } catch (Throwable var8) {
            try {
               os.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         os.close();
      } catch (IOException var9) {
         this.active = false;
         this.opted = false;
         LOG.warn("Could not update telemetry opt-in file, disabling and re-opting. Error: {}", var9.getMessage(), var9);
      }

   }

   @VisibleForTesting
   long getLastReport() {
      return this.lastReport;
   }
}
