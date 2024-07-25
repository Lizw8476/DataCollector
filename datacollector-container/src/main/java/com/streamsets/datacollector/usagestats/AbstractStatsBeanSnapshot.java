package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonSubTypes.Type;
import com.fasterxml.jackson.annotation.JsonTypeInfo.Id;
import com.google.common.annotations.VisibleForTesting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@JsonTypeInfo(
   use = Id.NAME
)
@JsonSubTypes({@Type(
   value = TelemetryStatsBeanSnapshot.class,
   name = "TelemetryStatsBeanSnapshot"
)})
public abstract class AbstractStatsBeanSnapshot {
   private Logger LOG = LoggerFactory.getLogger(AbstractStatsBeanSnapshot.class);
   protected StatsBean snapshot = new StatsBean();
   protected List<AbstractStatsExtension> extensions = new ArrayList();

   public long getSnapshotStartTime() {
      return this.snapshot.getStartTime();
   }

   public void incrementSnapshot(StatsBean newSnapshot) {
      if (this.snapshot.getSdcId() == null) {
         this.snapshot = new StatsBean(newSnapshot);
      } else {
         this.incrementEndTime(newSnapshot.getEndTime());
         this.incrementUpTime(newSnapshot.getUpTime());
         this.incrementPipelineRunReports(newSnapshot.getPipelineRunReports());
         this.incrementTelemetryExtras(newSnapshot);
         this.incrementExtensions(newSnapshot.getExtensions());
      }

   }

   protected void incrementTelemetryExtras(StatsBean newSnapshot) {
      this.incrementPipelineMilliseconds(newSnapshot.getPipelineMilliseconds());
      this.incrementStageMilliseconds(newSnapshot.getStageMilliseconds());
      this.incrementErrorCodes(newSnapshot.getErrorCodes());
      this.incrementCreateToPreview(newSnapshot.getCreateToPreview());
      this.incrementCreateToRun(newSnapshot.getCreateToRun());
   }

   protected void incrementEndTime(Long newEndTime) {
      this.snapshot.setEndTime(newEndTime);
   }

   protected void incrementUpTime(Long newUptime) {
      this.snapshot.setUpTime(this.snapshot.getUpTime() + newUptime);
   }

   protected void incrementPipelineMilliseconds(Long newPipelineMilliseconds) {
      this.snapshot.setPipelineMilliseconds(this.snapshot.getPipelineMilliseconds() + newPipelineMilliseconds);
   }

   protected void incrementPipelineRunReports(List<PipelineRunReport> newPipelineRunReports) {
      List<PipelineRunReport> updatedPipelineRunReports = new ArrayList();
      Iterator<PipelineRunReport> var3 = newPipelineRunReports.iterator();

      PipelineRunReport newReport;
      boolean found;
      Iterator var6;
      PipelineRunReport currentReport;
      while(var3.hasNext()) {
         newReport = var3.next();
         found = false;
         var6 = this.snapshot.getPipelineRunReports().iterator();

         while(var6.hasNext()) {
            currentReport = (PipelineRunReport)var6.next();
            if (newReport.equalsByJobActiveIdOrHashId(currentReport)) {
               if (currentReport.getFinalState() != null) {
                  this.LOG.warn("Internal Metering: Found a new report from an already finished job. Ignoring new report. jobActiveId: '{}'", currentReport.getJobActiveId());
               } else {
                  currentReport.setRunMillis(currentReport.getRunMillis() + newReport.getRunMillis());
                  currentReport.setBatchTime(currentReport.getBatchTime() + newReport.getBatchTime());
                  currentReport.setBatchLocalIdleTime(currentReport.getBatchLocalIdleTime() + newReport.getBatchLocalIdleTime());
                  currentReport.setBatchRemoteIdleTime(currentReport.getBatchRemoteIdleTime() + newReport.getBatchRemoteIdleTime());
                  currentReport.setInputRecordCount(currentReport.getInputRecordCount() + newReport.getInputRecordCount());
                  currentReport.setOutputRecordCount(currentReport.getOutputRecordCount() + newReport.getOutputRecordCount());
                  currentReport.setErrorRecordCount(currentReport.getErrorRecordCount() + newReport.getErrorRecordCount());
                  if (newReport.getFinalState() != null) {
                     currentReport.setFinalState(newReport.getFinalState());
                  }

                  updatedPipelineRunReports.add(currentReport);
               }

               found = true;
               break;
            }
         }

         if (!found) {
            updatedPipelineRunReports.add(newReport.clone());
         }
      }

      var3 = this.snapshot.getPipelineRunReports().iterator();

      while(var3.hasNext()) {
         this.LOG.warn("incrementPipelineRunReports get var3 type: '{}'", var3.next().getClass().toString());
         newReport = var3.next();
         found = false;
         var6 = updatedPipelineRunReports.iterator();

         while(var6.hasNext()) {
            currentReport = (PipelineRunReport)var6.next();
            if (newReport.equalsByJobActiveIdOrHashId(currentReport)) {
               found = true;
               break;
            }
         }

         if (!found) {
            updatedPipelineRunReports.add(newReport);
         }
      }

      this.snapshot.setPipelineRunReports(updatedPipelineRunReports);
   }

   protected void incrementExtensions(List newExtensions) {
      Map<String, StatsBeanExtension> extensionMap = (Map)newExtensions.stream().collect(Collectors.toMap(StatsBeanExtension::getName, UnaryOperator.identity()));
      this.snapshot.getExtensions().stream().filter((e) -> {
         return extensionMap.containsKey(e.getName());
      }).forEach((e) -> {
         e.incrementExtension((StatsBeanExtension)extensionMap.get(e.getName()));
      });
      Set currentExtensionNames = (Set)this.snapshot.getExtensions().stream().map(StatsBeanExtension::getName).collect(Collectors.toSet());
      extensionMap.entrySet().stream().filter((kv) -> {
         return !currentExtensionNames.contains(kv.getKey());
      }).forEach((kv) -> {
         this.snapshot.getExtensions().add((StatsBeanExtension)kv.getValue());
      });
   }

   public void updateExtensions(ActiveStats activeStats) {
      Set<String> currentExtensionNames = this.extensions.stream().map(AbstractStatsExtension::getName).collect(Collectors.toSet());
      List newExtensions = (List)activeStats.getExtensions().stream().filter((ne) -> {
         return !currentExtensionNames.contains(ne.getName());
      }).collect(Collectors.toList());
      newExtensions.addAll(this.extensions);
      this.extensions = newExtensions;
   }

   protected void incrementStageMilliseconds(Map newStageMilliseconds) {
   }

   protected void incrementErrorCodes(Map newErrorCodes) {
   }

   protected void incrementCreateToPreview(List newCreateToPreview) {
   }

   protected void incrementCreateToRun(List newCreateToRun) {
   }

   public StatsBean getSnapshot() {
      return this.snapshot;
   }

   public void clearSnapshot() {
      this.snapshot = new StatsBean();
      this.extensions = Collections.emptyList();
   }

   @VisibleForTesting
   public List<AbstractStatsExtension> getExtensions() {
      return this.extensions;
   }
}
