package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.hash.Hashing;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.metering.MeteringException;
import com.streamsets.datacollector.util.Configuration;
import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractStatsInfo {
   protected Logger LOG = LoggerFactory.getLogger(AbstractStatsInfo.class);
   protected ObjectMapper OBJECT_MAPPER = ObjectMapperFactory.get();
   private Configuration config;
   private String buildInfoVersion;
   private String runtimeInfoId;
   private int reportStatsBackOffCount = 0;
   private long reportStatsBackOffUntil = 0L;
   public static final long PERIOD_OF_TIME_TO_KEEP_STATS_IN_MILLIS;
   private final ReadWriteLock rwLock = new ReentrantReadWriteLock(true);

   protected void doWithLock(Runnable runnable, boolean writeLock) {
      Lock lock = writeLock ? this.rwLock.writeLock() : this.rwLock.readLock();
      lock.lock();

      try {
         runnable.run();
      } finally {
         lock.unlock();
      }

   }

   public Configuration getConfig() {
      return this.config;
   }

   public void setConfig(Configuration config) {
      this.config = config;
   }

   public String getRuntimeInfoId() {
      return this.runtimeInfoId;
   }

   public void setRuntimeInfoId(String runtimeInfoId) {
      this.runtimeInfoId = runtimeInfoId;
   }

   public String getBuildInfoVersion() {
      return this.buildInfoVersion;
   }

   public void setBuildInfoVersion(String buildInfoVersion) {
      this.buildInfoVersion = buildInfoVersion;
   }

   public abstract AbstractStatsBeanSnapshot getStatsBeanSnapshot();

   public abstract void setStatsBeanSnapshot(AbstractStatsBeanSnapshot var1);

   public void incrementSnapshot(StatsBean snapshot) {
      this.getStatsBeanSnapshot().incrementSnapshot(snapshot);
   }

   public void updateExtensions(ActiveStats activeStats) {
      this.getStatsBeanSnapshot().updateExtensions(activeStats);
   }

   String hashPipelineId(String pipelineId) {
      return computeHash(pipelineId);
   }

   private static String computeHash(String value) {
      return Hashing.sha256().newHasher().putString(value, Charset.forName("UTF-8")).hash().toString();
   }

   public boolean shouldReport(boolean forceNextReport, long currentTimeMillis, long reportStatsBackOffUntil) {
      if (this.getFirstNotReported() == null) {
         return false;
      } else if (forceNextReport) {
         this.LOG.debug("shouldReport because next report is forced");
         return true;
      } else if (reportStatsBackOffUntil > 0L) {
         if (reportStatsBackOffUntil > currentTimeMillis) {
            this.LOG.debug("shouldReport false until now ({}) >= reportStatsBackOffUntil({})", currentTimeMillis, reportStatsBackOffUntil);
            return false;
         } else {
            this.LOG.debug("shouldReport true since we need to retry a failure, now ({}) >= reportStatsBackOffUntil({})", currentTimeMillis, reportStatsBackOffUntil);
            return true;
         }
      } else {
         long oldestStartTime = this.getFirstNotReported().getStartTime();
         long delta = currentTimeMillis - oldestStartTime;
         boolean report = (double)delta > (double)TimeUnit.SECONDS.toMillis(this.getReportIntervalSeconds()) * 0.99;
         this.LOG.debug("shouldReport returning {} with oldest start time {} delta {}", new Object[]{report, oldestStartTime, delta});
         return report;
      }
   }

   protected abstract StatsBean getFirstNotReported();

   public boolean reportStats() {
      boolean reported = true;

      try {
         this.reportCollectedStats();
      } catch (MeteringException var3) {
         reported = false;
      }

      return reported;
   }

   public abstract void readCollectedStats();

   protected abstract void reportCollectedStats();

   public abstract AbstractStatsBeanSnapshot snapshot();

   public void reset() {
      this.doWithLock(() -> {
         this.getStatsBeanSnapshot().clearSnapshot();
      }, true);
   }

   public int getReportStatsBackOffCount() {
      return this.reportStatsBackOffCount;
   }

   public void setReportStatsBackOffCount(int reportStatsBackOffCount) {
      this.reportStatsBackOffCount = reportStatsBackOffCount;
   }

   public long getReportStatsBackOffUntil() {
      return this.reportStatsBackOffUntil;
   }

   public void setReportStatsBackOffUntil(long reportStatsBackOffUntil) {
      this.reportStatsBackOffUntil = reportStatsBackOffUntil;
   }

   public abstract void clearFirstNotReported();

   public abstract void saveCollectedStats();

   public abstract long getReportIntervalSeconds();

   static {
      PERIOD_OF_TIME_TO_KEEP_STATS_IN_MILLIS = TimeUnit.DAYS.toMillis(90L);
   }
}
