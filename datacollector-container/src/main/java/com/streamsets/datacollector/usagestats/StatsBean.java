package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import java.security.cert.Extension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StatsBean extends SystemStats {
   private Logger LOG = LoggerFactory.getLogger(StatsBean.class);
   private boolean reported;
   private long startTime;
   private long endTime;
   private long upTime;
   private long pipelineMilliseconds;
   private List<PipelineRunReport> pipelineRunReports;
   private Map<String, Object> stageMilliseconds;
   private long recordsOM;
   private Map<String, Long> errorCodes;
   private List<FirstPipelineUse> createToPreview;
   private List<FirstPipelineUse> createToRun;
   private List<StatsBeanExtension> extensions;
   private long activePipelines = -1;

   public StatsBean() {
      this.pipelineRunReports = Collections.emptyList();
      this.stageMilliseconds = new HashMap();
      this.errorCodes = new HashMap();
      this.createToPreview = Collections.emptyList();
      this.createToRun = Collections.emptyList();
      this.extensions = Collections.emptyList();
   }

   public StatsBean(StatsBean snapshot) {
      this.setSdcId(snapshot.getSdcId());
      this.setProductName(snapshot.getProductName());
      this.setVersion(snapshot.getVersion());
      this.setDataCollectorVersion(snapshot.getDataCollectorVersion());
      this.setBuildRepoSha(snapshot.getBuildRepoSha());
      this.setExtraInfo(snapshot.getExtraInfo());
      this.setDpmEnabled(snapshot.isDpmEnabled());
      this.setStaticWebDisabled(snapshot.isStaticWebDisabled());
      this.setActivationInfo(snapshot.getActivationInfo());
      this.setStartTime(snapshot.getStartTime());
      this.setEndTime(snapshot.getEndTime());
      this.setUpTime(snapshot.getUpTime());
      this.setPipelineMilliseconds(snapshot.getPipelineMilliseconds());
      this.setRecordsOM(snapshot.getRecordsOM());
      List<PipelineRunReport> runReports = new ArrayList();
      Iterator<PipelineRunReport> var3 = snapshot.getPipelineRunReports().iterator();

      while(var3.hasNext()) {
         PipelineRunReport runReport = (PipelineRunReport)var3.next();
         runReports.add((PipelineRunReport)runReport.clone());
         this.LOG.warn("incrementPipelineRunReports get var3 type: '{}'", var3.getClass().toString());
      }

      this.setPipelineRunReports(runReports);
      this.setStageMilliseconds(new HashMap(snapshot.getStageMilliseconds()));
      this.setErrorCodes(new HashMap(snapshot.getErrorCodes()));
      List createToPreview = new ArrayList();
      Iterator var8 = snapshot.getCreateToPreview().iterator();

      while(var8.hasNext()) {
         FirstPipelineUse firstPipelineUse = (FirstPipelineUse)var8.next();
         createToPreview.add((FirstPipelineUse)firstPipelineUse.clone());
      }

      this.setCreateToPreview(createToPreview);
      List createToRun = new ArrayList();
      Iterator var10 = snapshot.getCreateToRun().iterator();

      while(var10.hasNext()) {
         FirstPipelineUse firstPipelineUse = (FirstPipelineUse)var10.next();
         createToRun.add((FirstPipelineUse)firstPipelineUse.clone());
      }

      this.setCreateToRun(createToRun);
      this.setExtensions(new ArrayList(snapshot.getExtensions()));
   }

   public StatsBean(ActiveStats activeStats) {
      this();
      this.setSdcId(activeStats.getSdcId());
      this.setProductName(activeStats.getProductName());
      this.setVersion(activeStats.getVersion());
      this.setDataCollectorVersion(activeStats.getDataCollectorVersion());
      this.setBuildRepoSha(activeStats.getBuildRepoSha());
      this.setExtraInfo(activeStats.getExtraInfo());
      this.setDpmEnabled(activeStats.isDpmEnabled());
      this.setStaticWebDisabled(activeStats.isStaticWebDisabled());
      this.setStartTime(activeStats.getStartTime());
      this.setEndTime(activeStats.getEndTime());
      this.setUpTime(activeStats.getUpTime().getAccumulatedTime());
      long pipelineMilliseconds = 0L;

      UsageTimer timer;
      for(Iterator var4 = activeStats.getDeprecatedPipelines().iterator(); var4.hasNext(); pipelineMilliseconds += timer.getAccumulatedTime()) {
         timer = (UsageTimer)var4.next();
      }

      List runReports = new ArrayList();
      Iterator var12 = activeStats.getPipelineStats().entrySet().iterator();

      while(var12.hasNext()) {
         Map.Entry entry = (Map.Entry)var12.next();
         String hashedId = activeStats.hashPipelineId((String)entry.getKey());
         PipelineStats ps = (PipelineStats)entry.getValue();
         Iterator var9 = ps.getRuns().iterator();

         while(var9.hasNext()) {
            PipelineRunStats run = (PipelineRunStats)var9.next();
            pipelineMilliseconds += run.getTimer().getAccumulatedTime();
            runReports.add(new PipelineRunReport(hashedId, (String)entry.getKey(), run));
         }
      }

      this.setPipelineMilliseconds(pipelineMilliseconds);
      this.setPipelineRunReports(runReports);
      var12 = activeStats.getStages().iterator();

      while(var12.hasNext()) {
         timer = (UsageTimer)var12.next();
         this.getStageMilliseconds().put(timer.getName(), timer.getAccumulatedTime());
      }

      if (activeStats.getRecordCount() > 0L) {
         this.setRecordsOM((long)Math.log10((double)activeStats.getRecordCount()));
      } else {
         this.setRecordsOM(-1L);
      }

      this.setErrorCodes(new HashMap(activeStats.getErrorCodes()));
      this.createToPreview = this.getFirstUse(activeStats.getCreateToPreview());
      this.createToRun = this.getFirstUse(activeStats.getCreateToRun());
      this.extensions = (List)activeStats.getExtensions().stream().map(AbstractStatsExtension::report).collect(Collectors.toList());
      this.setActivationInfo(activeStats.getActivationInfo());
   }

   @NotNull List<FirstPipelineUse> getFirstUse(Map<String, FirstPipelineUse> map) {
      return (List)map.entrySet().stream().filter((e) -> {
         return ((FirstPipelineUse)e.getValue()).getFirstUseOn() > 0L;
      }).map((e) -> {
         return (FirstPipelineUse)e.getValue();
      }).collect(Collectors.toList());
   }

   @JsonInclude(Include.NON_DEFAULT)
   public boolean isReported() {
      return this.reported;
   }

   public StatsBean setReported() {
      this.reported = true;
      return this;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public void setStartTime(long startTime) {
      this.startTime = startTime;
   }

   public long getEndTime() {
      return this.endTime;
   }

   public void setEndTime(long endTime) {
      this.endTime = endTime;
   }

   public long getUpTime() {
      return this.upTime;
   }

   public void setUpTime(long upTime) {
      this.upTime = upTime;
   }

   public long getActivePipelines() {
      if (activePipelines < 0) {
         activePipelines = _getActivePipelines();
      }
      return activePipelines;
   }

   public void setActivePipelines(long activePipelines) {
      this.activePipelines = activePipelines;
   }

   public long _getActivePipelines() {
      List activePipelines = new ArrayList();
      Iterator<PipelineRunReport> var2 = this.pipelineRunReports.iterator();

      while(var2.hasNext()) {
         PipelineRunReport pipelineRunReport = (PipelineRunReport)var2.next();
         if (!activePipelines.contains(pipelineRunReport.getHashedId())) {
            activePipelines.add(pipelineRunReport.getHashedId());
         }
      }

      return (long)activePipelines.size();
   }

   public long getPipelineMilliseconds() {
      return this.pipelineMilliseconds;
   }

   public void setPipelineMilliseconds(long pipelineMilliseconds) {
      this.pipelineMilliseconds = pipelineMilliseconds;
   }

   public List<PipelineRunReport> getPipelineRunReports() {
      return this.pipelineRunReports;
   }

   public void setPipelineRunReports(List<PipelineRunReport> pipelineRunReports) {
      this.pipelineRunReports = pipelineRunReports;
   }

   public Map<String, Object> getStageMilliseconds() {
      return this.stageMilliseconds;
   }

   public void setStageMilliseconds(Map<String, Object> stageMilliseconds) {
      this.stageMilliseconds = stageMilliseconds;
   }

   public long getRecordsOM() {
      return this.recordsOM;
   }

   public void setRecordsOM(long recordsOM) {
      this.recordsOM = recordsOM;
   }

   public Map getErrorCodes() {
      return this.errorCodes;
   }

   public void setErrorCodes(Map errorCodes) {
      this.errorCodes = errorCodes;
   }

   public List<FirstPipelineUse> getCreateToPreview() {
      return this.createToPreview;
   }

   public StatsBean setCreateToPreview(List<FirstPipelineUse> createToPreview) {
      this.createToPreview = createToPreview;
      return this;
   }

   public List<FirstPipelineUse> getCreateToRun() {
      return this.createToRun;
   }

   public StatsBean setCreateToRun(List<FirstPipelineUse> createToRun) {
      this.createToRun = createToRun;
      return this;
   }

   public List<StatsBeanExtension> getExtensions() {
      return this.extensions;
   }

   public StatsBean setExtensions(List<StatsBeanExtension> extensions) {
      this.extensions = extensions;
      return this;
   }
}
