package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.execution.MeteringParameters;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.pipeline.api.ErrorCode;

import java.security.cert.Extension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ActiveStats extends SystemStats {
   private final Logger LOG = LoggerFactory.getLogger(ActiveStats.class);
   private TelemetryStatsInfo telemetryStatsInfo;
   private long startTime = System.currentTimeMillis();
   private long endTime;
   private UsageTimer upTime = (new UsageTimer()).setName("upTime");
   /** @deprecated */
   @Deprecated
   private ConcurrentHashMap<String, UsageTimer> deprecatedPipelines = new ConcurrentHashMap();
   private ConcurrentHashMap<String, PipelineStats> pipelineStats = new ConcurrentHashMap();
   private ConcurrentHashMap<String, UsageTimer> stages = new ConcurrentHashMap();
   private AtomicLong recordCount = new AtomicLong();
   private ConcurrentHashMap<String, Long> errorCodes = new ConcurrentHashMap();
   private ConcurrentHashMap<String, FirstPipelineUse> createToPreview = new ConcurrentHashMap();
   private ConcurrentHashMap<String, FirstPipelineUse> createToRun = new ConcurrentHashMap();
   private List<AbstractStatsExtension> extensions;

   @JsonCreator
   public ActiveStats(@JsonProperty("extensions") List<AbstractStatsExtension> extensions) {
      this.extensions = null == extensions ? Collections.emptyList() : extensions;
   }

   @JsonIgnore
   public ActiveStats setStatsInfo(TelemetryStatsInfo telemetryStatsInfo) {
      this.telemetryStatsInfo = telemetryStatsInfo;
      return this;
   }

   public List<AbstractStatsExtension> getExtensions() {
      return this.extensions;
   }

   public ActiveStats setExtensions(List callbacks) {
      this.extensions = callbacks;
      return this;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public ActiveStats setStartTime(long startTime) {
      this.startTime = startTime;
      return this;
   }

   public long getEndTime() {
      return this.endTime;
   }

   public ActiveStats setEndTime(long endTime) {
      this.endTime = endTime;
      return this;
   }

   public UsageTimer getUpTime() {
      return this.upTime;
   }

   public ActiveStats setUpTime(UsageTimer upTime) {
      this.upTime = upTime;
      return this;
   }

   public Map<String, PipelineStats> getPipelineStats() {
      return this.pipelineStats;
   }

   public ActiveStats setPipelineStats(Map pipelineStats) {
      this.pipelineStats.clear();
      this.pipelineStats.putAll(pipelineStats);
      return this;
   }

   /** @deprecated */
   @Deprecated
   @JsonProperty("pipelines")
   public ActiveStats setDeprecatedPipelines(List pipelines) {
      this.deprecatedPipelines.clear();
      Iterator var2 = pipelines.iterator();

      while(var2.hasNext()) {
         UsageTimer usageTimer = (UsageTimer)var2.next();
         this.deprecatedPipelines.put(usageTimer.getName(), usageTimer);
      }

      return this;
   }

   /** @deprecated */
   @Deprecated
   @JsonProperty("pipelines")
   public List<UsageTimer> getDeprecatedPipelines() {
      return new ArrayList(this.deprecatedPipelines.values());
   }

   public ActiveStats setStages(List stages) {
      this.stages.clear();
      Iterator var2 = stages.iterator();

      while(var2.hasNext()) {
         UsageTimer usageTimer = (UsageTimer)var2.next();
         this.stages.put(usageTimer.getName(), usageTimer);
      }

      return this;
   }

   public List<UsageTimer> getStages() {
      return new ArrayList(this.stages.values());
   }

   public long getRecordCount() {
      return this.recordCount.get();
   }

   public ActiveStats setRecordCount(long recordCount) {
      this.recordCount.set(recordCount);
      return this;
   }

   public ActiveStats startSystem() {
      this.upTime.start();
      this.safeInvokeCallbacks("startSystem", (c) -> {
         c.startSystem(this);
      });
      return this;
   }

   public ActiveStats stopSystem() {
      this.upTime.stop();
      this.safeInvokeCallbacks("stopSystem", (c) -> {
         c.stopSystem(this);
      });
      return this;
   }

   public ActiveStats setErrorCodes(Map errorCodes) {
      this.errorCodes.clear();
      this.errorCodes.putAll(errorCodes);
      return this;
   }

   public Map getErrorCodes() {
      return Collections.unmodifiableMap(this.errorCodes);
   }

   public Map getCreateToPreview() {
      return this.createToPreview;
   }

   public ActiveStats setCreateToPreview(Map<String, FirstPipelineUse>  createToPreview) {
      this.createToPreview = new ConcurrentHashMap();
      createToPreview.entrySet().stream().forEach((e) -> {
         this.createToPreview.put((String)e.getKey(), (FirstPipelineUse)((FirstPipelineUse)e.getValue()).clone());
      });
      return this;
   }

   public Map getCreateToRun() {
      return this.createToRun;
   }

   public ActiveStats setCreateToRun(Map<String, FirstPipelineUse>  createToRun) {
      this.createToRun = new ConcurrentHashMap();
      createToRun.entrySet().stream().forEach((e) -> {
         this.createToRun.put((String)e.getKey(), (FirstPipelineUse)((FirstPipelineUse)e.getValue()).clone());
      });
      return this;
   }

   public String hashPipelineId(String id) {
      return this.telemetryStatsInfo.hashPipelineId(id);
   }

   public ActiveStats createPipeline(String pipelineId) {
      long now = System.currentTimeMillis();
      this.createToPreview.put(pipelineId, (new FirstPipelineUse()).setCreatedOn(now));
      this.createToRun.put(pipelineId, (new FirstPipelineUse()).setCreatedOn(now));
      this.safeInvokeCallbacks("createPipeline", (c) -> {
         c.createPipeline(this, pipelineId);
      });
      return this;
   }

   public ActiveStats previewPipeline(String pipelineId) {
      FirstPipelineUse created = (FirstPipelineUse)this.createToPreview.get(pipelineId);
      if (created != null && created.getFirstUseOn() == -1L) {
         created.setFirstUseOn(System.currentTimeMillis());
      }

      this.safeInvokeCallbacks("previewPipeline", (c) -> {
         c.previewPipeline(this, pipelineId);
      });
      return this;
   }

   public ActiveStats startPipeline(PipelineConfiguration pipeline) {
      this.LOG.debug("Starting UsageTimers for '{}' pipeline and its stages", pipeline.getPipelineId());
      FirstPipelineUse created = (FirstPipelineUse)this.createToRun.get(pipeline.getPipelineId());
      if (created != null && created.getFirstUseOn() == -1L) {
         created.setFirstUseOn(System.currentTimeMillis());
         created.setStageCount(pipeline.getStages().size());
      }

      this.safeInvokeCallbacks("startPipeline", (c) -> {
         c.startPipeline(this, pipeline);
      });
      return this;
   }

   public ActiveStats stopPipeline(PipelineConfiguration pipeline) {
      this.LOG.debug("Stopping UsageTimers for '{}' pipeline and its stages", pipeline.getPipelineId());
      this.safeInvokeCallbacks("stopPipeline", (c) -> {
         c.stopPipeline(this, pipeline);
      });
      return this;
   }

   public void errorCode(ErrorCode errorCode) {
      this.errorCodes.merge(errorCode.getCode(), 1L, (k, v) -> {
         return v + 1L;
      });
   }
   public ActiveStats incrementRecordCount(long count) {
      this.recordCount.addAndGet(count);
      return this;
   }

   public ActiveStats previewStatusChanged(PreviewStatus previewStatus, String id, Previewer previewer) {
      this.LOG.trace("Preview stateChange to {} with pipeline id {} - {}", new Object[]{previewStatus, id, previewer == null ? "<evicted>" : previewer.getName()});
      if (previewer != null) {
         this.safeInvokeCallbacks("previewStatusChanged", (c) -> {
            c.previewStatusChanged(this, previewStatus, previewer);
         });
      }

      return this;
   }

   public ActiveStats incrementBatchTimes(String pipelineId, long batchTime, long batchLocalIdleTime, long batchRemoteIdleTime) {
      PipelineStats stats = (PipelineStats)this.pipelineStats.get(pipelineId);
      if (stats != null) {
         stats.incrementBatchTimes(batchTime, batchLocalIdleTime, batchRemoteIdleTime);
      }

      return this;
   }

   public ActiveStats incrementRecordCounts(String pipelineId, long inputRecordCount, long outputRecordCount, long errorRecordCount) {
      PipelineStats stats = (PipelineStats)this.pipelineStats.get(pipelineId);
      if (stats != null) {
         stats.incrementRecordCounts(inputRecordCount, outputRecordCount, errorRecordCount);
      }

      return this;
   }

   public ActiveStats pipelineStatusChanged(PipelineStatus pipelineStatus, PipelineConfiguration conf, Pipeline pipeline, MeteringParameters meteringParameters) {
      this.LOG.trace("Pipeline stateChange for {} to {} with runnerCount {}", new Object[]{conf == null ? "null" : conf.getPipelineId(), pipelineStatus, pipeline == null ? "null" : pipeline.getNumOfRunners()});
      if (pipelineStatus.isActive()) {
         this.pipelineActive(pipelineStatus, conf, pipeline, meteringParameters);
      } else {
         this.pipelineInactive(pipelineStatus, conf, pipeline);
      }

      this.safeInvokeCallbacks("pipelineStatusChanged", (c) -> {
         c.pipelineStatusChanged(this, pipelineStatus, conf, pipeline);
      });
      return this;
   }

   private void pipelineActive(PipelineStatus status, PipelineConfiguration config, Pipeline p, MeteringParameters meteringParameters) {
      if (config != null) {
         String pid = config.getPipelineId();
         PipelineStats statsEntry = (PipelineStats)this.pipelineStats.computeIfAbsent(pid, (k) -> {
            return new PipelineStats();
         });
         boolean netNewRun = statsEntry.pipelineActive(status, config, p, meteringParameters);
         if (netNewRun) {
            Iterator var8 = config.getStages().iterator();

            while(var8.hasNext()) {
               StageConfiguration stageConfiguration = (StageConfiguration)var8.next();
               String name = stageConfiguration.getLibrary() + "::" + stageConfiguration.getStageName();
               UsageTimer stageUsageTimer = (UsageTimer)this.stages.computeIfAbsent(name, (key) -> {
                  return (new UsageTimer()).setName(name);
               });
               stageUsageTimer.start();
            }
         }

      }
   }

   private void pipelineInactive(PipelineStatus finalState, PipelineConfiguration conf, Pipeline p) {
      if (conf != null) {
         String pid = conf.getPipelineId();
         boolean stopStageTimers = false;
         PipelineStats statsEntry = (PipelineStats)this.pipelineStats.get(pid);
         if (statsEntry != null) {
            stopStageTimers = statsEntry.pipelineInactive(finalState.name(), conf, p);
         }

         if (stopStageTimers) {
            Iterator var7 = conf.getStages().iterator();

            while(var7.hasNext()) {
               StageConfiguration stageConfiguration = (StageConfiguration)var7.next();
               String name = stageConfiguration.getLibrary() + "::" + stageConfiguration.getStageName();
               UsageTimer stageUsageTimer = (UsageTimer)this.stages.get(name);
               if (stageUsageTimer != null) {
                  if (!stageUsageTimer.stopIfRunning()) {
                     this.LOG.warn("UsageTimer for '{}' stage not not running on stopPipeline for '{}' pipeline", name, pid);
                  }
               } else {
                  this.LOG.warn("UsageTimer for '{}' stage not found on stopPipeline for '{}' pipeline", name, pid);
               }
            }
         }

      }
   }

   Map removeUsedAndExpired(Map<String, FirstPipelineUse> map, long expiredTime) {
      return (Map)map.entrySet().stream().filter((e) -> {
         return ((FirstPipelineUse)e.getValue()).getFirstUseOn() == -1L && ((FirstPipelineUse)e.getValue()).getCreatedOn() > expiredTime;
      }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (f1, f2) -> {
         throw new UnsupportedOperationException();
      }, ConcurrentHashMap::new));
   }

   public ActiveStats roll() {
      long now = System.currentTimeMillis();
      this.setEndTime(now);
      ActiveStats statsBean = (ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)(new ActiveStats(this.rollExtensions())).setStatsInfo(this.telemetryStatsInfo).setSdcId(this.getSdcId())).setProductName(this.getProductName())).setStartTime(now).setDataCollectorVersion(this.getDataCollectorVersion())).setBuildRepoSha(this.getBuildRepoSha())).setExtraInfo(this.getExtraInfo())).setDpmEnabled(this.isDpmEnabled())).setStaticWebDisabled(this.isStaticWebDisabled())).setUpTime(this.getUpTime().roll()).setActivationInfo(this.getActivationInfo());
      statsBean.setDeprecatedPipelines((List)this.getDeprecatedPipelines().stream().filter((u) -> {
         return u.getMultiplier() > 0;
      }).map(UsageTimer::roll).collect(Collectors.toList()));
      statsBean.setPipelineStats((Map)this.getPipelineStats().entrySet().stream().map((e) -> {
         return ImmutablePair.of((String)e.getKey(), ((PipelineStats)e.getValue()).roll());
      }).filter((p) -> {
         return ((PipelineStats)p.getRight()).getRuns().size() > 0;
      }).collect(Collectors.toConcurrentMap(ImmutablePair::getLeft, ImmutablePair::getRight, (k, v) -> {
         throw new UnsupportedOperationException("Should be no merges of pipeline stats");
      })));
      statsBean.setStages((List)this.getStages().stream().filter((u) -> {
         return u.getMultiplier() > 0;
      }).map(UsageTimer::roll).collect(Collectors.toList()));
      long expiredTime = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30L);
      statsBean.setCreateToPreview(this.removeUsedAndExpired(this.getCreateToPreview(), expiredTime));
      statsBean.setCreateToRun(this.removeUsedAndExpired(this.getCreateToRun(), expiredTime));
      return statsBean;
   }

   public ActiveStats snapshot() {
      ActiveStats snapshot = (ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)((ActiveStats)(new ActiveStats(this.snapshotExtensions())).setStatsInfo(this.telemetryStatsInfo).setSdcId(this.getSdcId())).setProductName(this.getProductName())).setStartTime(this.getStartTime()).setDataCollectorVersion(this.getDataCollectorVersion())).setBuildRepoSha(this.getBuildRepoSha())).setExtraInfo(this.getExtraInfo())).setDpmEnabled(this.isDpmEnabled())).setStaticWebDisabled(this.isStaticWebDisabled())).setErrorCodes(this.errorCodes).setUpTime(this.getUpTime().snapshot()).setRecordCount(this.getRecordCount()).setActivationInfo(this.getActivationInfo());
      snapshot.setDeprecatedPipelines((List)this.getDeprecatedPipelines().stream().map(UsageTimer::snapshot).collect(Collectors.toList()));
      snapshot.setPipelineStats((Map)this.getPipelineStats().entrySet().stream().collect(Collectors.toConcurrentMap((e) -> {
         return (String)e.getKey();
      }, (e) -> {
         return ((PipelineStats)e.getValue()).snapshot();
      }, (k, v) -> {
         throw new UnsupportedOperationException("Should be no merges of pipeline stats");
      })));
      snapshot.setStages((List)this.getStages().stream().map(UsageTimer::snapshot).collect(Collectors.toList()));
      snapshot.setCreateToPreview(this.getCreateToPreview());
      snapshot.setCreateToRun(this.getCreateToRun());
      return snapshot;
   }

   private void safeInvokeCallbacks(String methodName, Consumer<AbstractStatsExtension> lambda) {
      this.extensions.stream().forEachOrdered((c) -> {
         try {
            lambda.accept(c);
         } catch (Exception var5) {
            this.LOG.error("Error processing callback {}.{}", new Object[]{c.getName(), methodName, var5});
         }

      });
   }

   private List rollExtensions() {
      return (List)this.extensions.stream().map((e) -> {
         return e.rollAndPopulateStatsInfo(this);
      }).collect(Collectors.toList());
   }

   private List snapshotExtensions() {
      return (List)this.extensions.stream().map(AbstractStatsExtension::snapshotAndPopulateStatsInfo).collect(Collectors.toList());
   }
}
