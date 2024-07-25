package com.streamsets.datacollector.usagestats;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.streamsets.datacollector.execution.MeteringParameters;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metering.MeteringData;
import com.streamsets.datacollector.metering.MeteringDataSinkTasks;
import com.streamsets.datacollector.util.Configuration;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class MeteringStatsInfo extends AbstractStatsInfo {
   private final List<MeteringData> collectedStats = new ArrayList();
   private final MeteringDataSinkTasks meteringDataSinkTasks;
   private MeteringStatsBeanSnapshot meteringStatsBeanSnapshot = new MeteringStatsBeanSnapshot();
   private StatsBean firstNotReported;
   private final Cache meteringParameters;
   private final RuntimeInfo runtimeInfo;
   private final Configuration configuration;

   public MeteringStatsInfo(RuntimeInfo runtimeInfo, Configuration config) {
      this.meteringDataSinkTasks = new MeteringDataSinkTasks(config, runtimeInfo);
      this.meteringParameters = CacheBuilder.newBuilder().expireAfterAccess(AbstractStatsCollectorTask.METERING_ROLL_PERIOD_CONFIG_MAX * 2L, TimeUnit.MILLISECONDS).build();
      this.runtimeInfo = runtimeInfo;
      this.configuration = config;
   }

   @VisibleForTesting
   void clearStoredData() {
      this.meteringParameters.invalidateAll();
   }

   public AbstractStatsBeanSnapshot getStatsBeanSnapshot() {
      return this.meteringStatsBeanSnapshot;
   }

   public void setStatsBeanSnapshot(AbstractStatsBeanSnapshot statsBeanSnapshot) {
      this.meteringStatsBeanSnapshot = (MeteringStatsBeanSnapshot)statsBeanSnapshot;
   }

   public void collectSnapshot() {
      this.doWithLock(() -> {
         List<MeteringData> meteringData = convert((MeteringStatsBeanSnapshot)this.getStatsBeanSnapshot());
         this.collectedStats.addAll(meteringData);
         if (this.firstNotReported == null) {
            this.firstNotReported = this.getStatsBeanSnapshot().getSnapshot();
         }

         this.getStatsBeanSnapshot().clearSnapshot();
      }, true);
   }

   protected StatsBean getFirstNotReported() {
      return this.firstNotReported;
   }

   public void readCollectedStats() {
      this.meteringDataSinkTasks.getReader().accept(this.collectedStats);
   }

   public void saveCollectedStats() {
      this.meteringDataSinkTasks.getWriter().accept(this.collectedStats);
   }

   public void reportCollectedStats() {
      this.meteringDataSinkTasks.getReporter().accept(this.collectedStats);
      this.meteringDataSinkTasks.getCleaner().run();
   }

   public MeteringStatsBeanSnapshot snapshot() {
      MeteringStatsInfo[] snapshotHolder = new MeteringStatsInfo[1];
      this.doWithLock(() -> {
         MeteringStatsInfo snapshot = new MeteringStatsInfo(this.runtimeInfo, this.configuration);
         snapshot.setStatsBeanSnapshot(this.getStatsBeanSnapshot());
         snapshotHolder[0] = snapshot;
      }, false);
      return (MeteringStatsBeanSnapshot)snapshotHolder[0].getStatsBeanSnapshot();
   }

   public void addMeteringParameters(String pipelineId, MeteringParameters params) {
      this.meteringParameters.put(pipelineId, params);
   }

   public MeteringParameters getMeteringParameters(String pipelineId) {
      MeteringParameters parameters = (MeteringParameters)this.meteringParameters.getIfPresent(pipelineId);
      return parameters == null ? MeteringParameters.EMPTY : parameters;
   }

   public void reset() {
      super.reset();
   }

   public void clearFirstNotReported() {
      this.firstNotReported = null;
   }

   public long getReportIntervalSeconds() {
      return this.meteringDataSinkTasks.getReportIntervalSeconds();
   }

   public static List convert(MeteringStatsBeanSnapshot stats) {
      List list = new ArrayList();
      stats.getSnapshot().getPipelineRunReports().forEach((report) -> {
         MeteringData metering = (new MeteringData()).setUserId(report.getUserId()).setPipelineId(report.getPipelineId()).setJobId(report.getJobId()).setRunId(report.getRunId()).setJobActiveEngineId(report.getJobActiveId()).setStartTime(getStart(stats, report)).setEndTime(getEnd(stats, report)).setMetrics(new HashMap() {
            {
               this.put("pipeline.runner_count", BigDecimal.valueOf(report.getRunnerCount()));
               this.put("pipeline.batch_time", BigDecimal.valueOf(report.getBatchTime()));
               this.put("pipeline.local_idle_time", BigDecimal.valueOf(report.getBatchLocalIdleTime()));
               this.put("pipeline.remote_idle_time", BigDecimal.valueOf(report.getBatchRemoteIdleTime()));
               this.put("pipeline.input_record_count", BigDecimal.valueOf(report.getInputRecordCount()));
               this.put("pipeline.output_record_count", BigDecimal.valueOf(report.getOutputRecordCount()));
               this.put("pipeline.error_record_count", BigDecimal.valueOf(report.getErrorRecordCount()));
            }
         });
         list.add(metering);
      });
      return list;
   }

   protected static long getStart(MeteringStatsBeanSnapshot stats, PipelineRunReport report) {
      return Math.max(stats.getSnapshot().getStartTime(), report.getStartTime());
   }

   protected static long getEnd(MeteringStatsBeanSnapshot stats, PipelineRunReport report) {
      return report.getFinalState() == null ? stats.getSnapshot().getEndTime() : getStart(stats, report) + report.getRunMillis();
   }
}
