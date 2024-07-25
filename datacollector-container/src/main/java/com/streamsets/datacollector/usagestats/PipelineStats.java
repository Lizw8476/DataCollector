package com.streamsets.datacollector.usagestats;

import com.google.common.base.Strings;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.MeteringParameters;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.runner.Pipeline;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class PipelineStats {
   private List<PipelineRunStats> runs = new ArrayList();

   public synchronized List<PipelineRunStats> getRuns() {
      return this.runs;
   }

   public synchronized PipelineStats setRuns(List runs) {
      this.runs = runs;
      return this;
   }

   public boolean pipelineActive(PipelineStatus status, PipelineConfiguration conf, Pipeline p, MeteringParameters meteringParameters) {
      String pid = conf.getPipelineId();
      long startTime = System.currentTimeMillis();
      synchronized(this) {
         boolean alreadyRunning = false;
         boolean timerStarted = false;
         PipelineRunStats lastRun = this.getLastRun();
         if (null != lastRun) {
            if (lastRun.getTimer().isRunning()) {
               alreadyRunning = true;
               timerStarted = false;
            } else if (lastRun.getFinalState() == null) {
               lastRun.getTimer().start();
               alreadyRunning = true;
               timerStarted = true;
            }

            if (alreadyRunning) {
               if (!PipelineStatus.STARTING.equals(status)) {
                  if (lastRun.getRunnerCount() < 0L) {
                     lastRun.setRunnerCount(p);
                  }

                  if (lastRun.getExecutionMode() == null) {
                     lastRun.setExecutionMode(conf);
                  }
               }

               return timerStarted;
            }
         }

         PipelineRunStats record = (new PipelineRunStats()).setMeteringParameters(meteringParameters).setStartTime(startTime).setTimer((new UsageTimer()).setName(pid).start()).setControlHubJobRunCount(p);
         if (!PipelineStatus.STARTING.equals(status)) {
            record.setExecutionMode(conf);
            record.setRunnerCount(p);
         }

         this.runs.add(record);
         return true;
      }
   }

   public synchronized boolean pipelineInactive(String finalState, PipelineConfiguration conf, Pipeline p) {
      return this.stopLastEntryIfRunning(finalState, conf, p);
   }

   public boolean incrementBatchTimes(long batchTime, long batchLocalIdletime, long batchRemoteIdleTime) {
      PipelineRunStats lastRun = this.getLastRun();
      if (null != lastRun && lastRun.getTimer().isRunning()) {
         lastRun.incrementBatchTime(batchTime);
         lastRun.incrementBatchLocalIdleTime(batchLocalIdletime);
         lastRun.incrementBatchRemoteIdleTime(batchRemoteIdleTime);
         return true;
      } else {
         return false;
      }
   }

   public boolean incrementRecordCounts(long inputRecordCount, long outputRecordCount, long errorRecordCount) {
      PipelineRunStats lastRun = this.getLastRun();
      if (null != lastRun && lastRun.getTimer().isRunning()) {
         lastRun.incrementInputRecordCount(inputRecordCount);
         lastRun.incrementOutputRecordCount(outputRecordCount);
         lastRun.incrementErrorRecordCount(errorRecordCount);
         return true;
      } else {
         return false;
      }
   }

   private synchronized boolean stopLastEntryIfRunning(String finalState, PipelineConfiguration conf, Pipeline p) {
      PipelineRunStats lastRun = this.getLastRun();
      if (null != lastRun && lastRun.getTimer().isRunning()) {
         lastRun.getTimer().stop();
         lastRun.setFinalState(finalState);
         if (lastRun.getRunnerCount() < 0L) {
            lastRun.setRunnerCount(p);
         }

         if (Strings.isNullOrEmpty(lastRun.getExecutionMode())) {
            lastRun.setExecutionMode(conf);
         }

         return true;
      } else {
         return false;
      }
   }

   private synchronized PipelineRunStats getLastRun() {
      List runs = this.getRuns();
      return runs.isEmpty() ? null : (PipelineRunStats)runs.get(runs.size() - 1);
   }

   public PipelineStats roll() {
      return (new PipelineStats()).setRuns((List)this.getRuns().stream().filter((r) -> {
         return r.getFinalState() == null;
      }).map((e) -> {
         return e.roll();
      }).collect(Collectors.toList()));
   }

   public PipelineStats snapshot() {
      return (new PipelineStats()).setRuns((List)this.getRuns().stream().map((e) -> {
         return e.snapshot();
      }).collect(Collectors.toList()));
   }
}
