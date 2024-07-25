package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state;

import com.codahale.metrics.Gauge;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerSession;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCSourceMetricsCaption;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCSourceMetricsComparator;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCSourceMetricsTitle;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.RedoLog;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCSourceMiningState;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TimeZone;
import org.joda.time.Interval;
import org.joda.time.Period;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OracleCDCSourceMetrics {
   private static final Logger LOG = LoggerFactory.getLogger(OracleCDCSourceMetrics.class);
   public static final long snapshotInterval = 0L;
   private Gauge currentWindowGauge;
   private Gauge currentOperationGauge;
   private Gauge lastAcceptedOperationGauge;
   private Gauge processedInputGauge;
   private Gauge analyzedCountersGauge;
   private Gauge acceptedCountersGauge;
   private Gauge discardedCountersGauge;
   private Gauge memoryCountersGauge;
   private Gauge iterationsGauge;
   private Gauge redologsGauge;

   public OracleCDCSourceMetrics(Stage.Context context, OracleCDCSourceState state) {
      this.initializeGauges(context, state);
   }

   private void initializeGauges(Stage.Context context, OracleCDCSourceState state) {
      state.setServerTimeZone(OracleCDCSourceState.getLabelForTimeZoneId(state.getServerZoneId()));
      state.setDatabaseTimeZone(OracleCDCSourceState.getLabelForTimeZoneId(state.getDatabaseZoneId()));
      this.currentWindowGauge = context.createGauge(OracleCDCSourceMetricsTitle.CURRENT_WINDOW_TITLE.getName(), OracleCDCSourceMetricsComparator.CURRENT_WINDOW_TITLE.getComparator());
      this.currentOperationGauge = context.createGauge(OracleCDCSourceMetricsTitle.CURRENT_OPERATION_TITLE.getName(), OracleCDCSourceMetricsComparator.CURRENT_OPERATION_TITLE.getComparator());
      this.lastAcceptedOperationGauge = context.createGauge(OracleCDCSourceMetricsTitle.LAST_ACCEPTED_OPERATION_TITLE.getName(), OracleCDCSourceMetricsComparator.LAST_ACCEPTED_OPERATION_TITLE.getComparator());
      this.processedInputGauge = context.createGauge(OracleCDCSourceMetricsTitle.PROCESSED_INPUT_TITLE.getName(), OracleCDCSourceMetricsComparator.PROCESSED_INPUT_TITLE.getComparator());
      this.analyzedCountersGauge = context.createGauge(OracleCDCSourceMetricsTitle.ANALYZED_OPERATIONS_TITLE.getName(), OracleCDCSourceMetricsComparator.ANALYZED_OPERATIONS_TITLE.getComparator());
      this.acceptedCountersGauge = context.createGauge(OracleCDCSourceMetricsTitle.ACCEPTED_OPERATIONS_TITLE.getName(), OracleCDCSourceMetricsComparator.ACCEPTED_OPERATIONS_TITLE.getComparator());
      this.discardedCountersGauge = context.createGauge(OracleCDCSourceMetricsTitle.DISCARDED_OPERATIONS_TITLE.getName(), OracleCDCSourceMetricsComparator.DISCARDED_OPERATIONS_TITLE.getComparator());
      this.memoryCountersGauge = context.createGauge(OracleCDCSourceMetricsTitle.MEMORY_COUNTERS_TITLE.getName(), OracleCDCSourceMetricsComparator.MEMORY_COUNTERS_TITLE.getComparator());
      this.iterationsGauge = context.createGauge(OracleCDCSourceMetricsTitle.ITERATIONS_TITLE.getName(), OracleCDCSourceMetricsComparator.ITERATIONS_TITLE.getComparator());
      this.redologsGauge = context.createGauge(OracleCDCSourceMetricsTitle.REDOLOGS_TITLE.getName(), OracleCDCSourceMetricsComparator.REDOLOGS_TITLE.getComparator());
   }

   public boolean publishGauges(OracleCDCSourceState state) {
      boolean newSnapshot = state.getLastSnapshot() == null || LocalDateTime.now().atZone(ZoneId.systemDefault()).toEpochSecond() - state.getLastSnapshot().atZone(ZoneId.systemDefault()).toEpochSecond() > 0L;
      return newSnapshot;
   }

   public void populateGauges(Stage.Context context, LogMinerSession session, OracleCDCSourceState state) {
      boolean resetArchiveLogs = state.updateRedologList(session == null ? null : session.getCurrentLogList(), session == null ? null : session.getCurrentLogList().getCurrentLogListLastUpdate());
      if (this.publishGauges(state)) {
         StringJoiner joiner = new StringJoiner(" / ");
         joiner.add(state.getZoneId().get() != null ? ((ZoneId)state.getZoneId().get()).toString() : "?");
         joiner.add(state.getTimeZone().get() != null ? OracleCDCSourceState.numericMetricsFormat.format((long)(((TimeZone)state.getTimeZone().get()).getRawOffset() / 1000 / 3600)) + "h" : "?");
         joiner.add(state.getTimeZone().get() != null ? OracleCDCSourceState.numericMetricsFormat.format((long)(((TimeZone)state.getTimeZone().get()).getDSTSavings() / 1000 / 3600)) + "h" : "?");
         joiner.add(state.getTimeZone().get() != null ? Boolean.toString(((TimeZone)state.getTimeZone().get()).useDaylightTime()) : "?");
         joiner.add(state.getRulesVersion().get() != null ? ((String)state.getRulesVersion().get()).toString() : "?");
         ((Map)this.currentWindowGauge.getValue()).put(OracleCDCSourceMetricsCaption.WINDOW_TIME_ZONE.getName(), joiner.toString());
         ((Map)this.currentWindowGauge.getValue()).put(OracleCDCSourceMetricsCaption.WINDOW_MINING_STATE.getName(), state.getWindowStartTime().get() != null ? (((OracleCDCSourceMiningState)state.getWindowMiningState().get()).equals(OracleCDCSourceMiningState.ACTIVE) ? ((OracleCDCSourceMiningState)state.getWindowMiningState().get()).getCaption() : String.format(((OracleCDCSourceMiningState)state.getWindowMiningState().get()).getCaption(), OracleCDCSourceState.numericMetricsFormat.format(state.getWindowRemainingPauseTime()))) : "-");
         ((Map)this.currentWindowGauge.getValue()).put(OracleCDCSourceMetricsCaption.WINDOW_START_TIME.getName(), state.getWindowStartTime().get() != null ? OracleCDCSourceState.timeMetricsFormat.format((TemporalAccessor)state.getWindowStartTime().get()) + "  " + state.getDatabaseTimeZone() : "-");
         ((Map)this.currentWindowGauge.getValue()).put(OracleCDCSourceMetricsCaption.WINDOW_END_TIME.getName(), state.getWindowEndTime().get() != null ? OracleCDCSourceState.timeMetricsFormat.format((TemporalAccessor)state.getWindowEndTime().get()) + "  " + state.getDatabaseTimeZone() : "-");
         ((Map)this.currentWindowGauge.getValue()).put(OracleCDCSourceMetricsCaption.WINDOW_START_SCN.getName(), state.getWindowStartSCN() != null ? state.getWindowStartSCN() : "-");
         ((Map)this.currentWindowGauge.getValue()).put(OracleCDCSourceMetricsCaption.WINDOW_START_SEQUENCE.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getWindowStartSequence()));
         ((Map)this.currentWindowGauge.getValue()).put(OracleCDCSourceMetricsCaption.WINDOW_CURRENT.getName(), state.getWindowCurrent().get() ? "Yes" : "No");
         ((Map)this.currentOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.CURRENT_OPERATION_TIME.getName(), state.getCurrentOperationTime().get() != null ? OracleCDCSourceState.timeMetricsFormat.format((TemporalAccessor)state.getCurrentOperationTime().get()) + "  " + state.getDatabaseTimeZone() : "-");
         ((Map)this.currentOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.CURRENT_OPERATION_SCN.getName(), state.getCurrentOperationSCN() != null ? state.getCurrentOperationSCN() : "-");
         ((Map)this.currentOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.CURRENT_OPERATION_SEQUENCE.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getCurrentOperationSequence()));
         ((Map)this.currentOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.CURRENT_OPERATION_TRANSACTION.getName(), state.getCurrentOperationTransaction() != null ? state.getCurrentOperationTransaction() : "-");
         ((Map)this.currentOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.CURRENT_OPERATION_ARCHIVING_NECESSARY.getName(), state.getCurrentOperationArchivingNecessary() != null ? state.getCurrentOperationArchivingNecessary() : "Not necessary");
         ((Map)this.lastAcceptedOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.LAST_OPERATION_TIME.getName(), state.getLastOperationTime().get() != null ? OracleCDCSourceState.timeMetricsFormat.format((TemporalAccessor)state.getLastOperationTime().get()) + "  " + state.getDatabaseTimeZone() : "-");
         ((Map)this.lastAcceptedOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.LAST_OPERATION_SCN.getName(), state.getLastOperationSCN() != null ? state.getLastOperationSCN() : "-");
         ((Map)this.lastAcceptedOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.LAST_OPERATION_SEQUENCE.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getLastOperationSequence()));
         ((Map)this.lastAcceptedOperationGauge.getValue()).put(OracleCDCSourceMetricsCaption.LAST_OPERATION_TRANSACTION.getName(), state.getLastOperationTransaction() != null ? state.getLastOperationTransaction() : "-");
         ((Map)this.processedInputGauge.getValue()).put(OracleCDCSourceMetricsCaption.TRANSACTIONS_PROCESSED.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getTransactionsProcessed()));
         ((Map)this.processedInputGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_PROCESSED.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsProcessed()));
         ((Map)this.processedInputGauge.getValue()).put(OracleCDCSourceMetricsCaption.RECORDS_PROCESSED.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getRecordsProcessed()));
         ((Map)this.analyzedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_ANALYZED_DDL.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsAnalyzedDDL()));
         ((Map)this.analyzedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_ANALYZED_DML.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsAnalyzedDML()));
         ((Map)this.analyzedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_ANALYZED_TC.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsAnalyzedTC()));
         ((Map)this.analyzedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.TRANSACTIONS_ANALYZED.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getTransactionsAnalyzed()));
         ((Map)this.acceptedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_ACCEPTED_DDL.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsAcceptedDDL()));
         ((Map)this.acceptedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_ACCEPTED_DML.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsAcceptedDML()));
         ((Map)this.acceptedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_ACCEPTED_TC.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsAcceptedTC()));
         ((Map)this.acceptedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.TRANSACTIONS_ACCEPTED.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getTransactionsAccepted()));
         ((Map)this.discardedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_DISCARDED_FILTER.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsDiscardedFilter()));
         ((Map)this.discardedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_DISCARDED_ANCIENT.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsDiscardedAncient()));
         ((Map)this.discardedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_DISCARDED_DUPLICATE.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsDiscardedDuplicate()));
         ((Map)this.discardedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_DISCARDED_ROLLBACK.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsDiscardedRollback()));
         ((Map)this.discardedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_DISCARDED_OBSOLETE.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsDiscardedObsolete()));
         ((Map)this.discardedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_DISCARDED_OVERLAPPING.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsDiscardedOverlapping()));
         ((Map)this.discardedCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_DISCARDED_EXPIRED.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsDiscardedExpired()) + " (" + OracleCDCSourceState.numericMetricsFormat.format(state.getTransactionsDiscardedExpired()) + " transaction" + (state.getTransactionsDiscardedExpired().get() == 1L ? "" : "s") + ")");
         ((Map)this.memoryCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.TRANSACTIONS_IN_MEMORY.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getTransactionsInMemory()));
         ((Map)this.memoryCountersGauge.getValue()).put(OracleCDCSourceMetricsCaption.OPERATIONS_IN_MEMORY.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getOperationsInMemory()));
         ((Map)this.iterationsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_ITERATION.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getProcessIteration()));
         ((Map)this.iterationsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_ITERATION_START.getName(), state.getProcessIterationStart().get() != null ? OracleCDCSourceState.timeMetricsFormat.format((TemporalAccessor)state.getProcessIterationStart().get()) + "  " + state.getServerTimeZone() : "-");
         Date startDate;
         Date endDate;
         Interval interval;
         Period period;
         if (state.getProcessIterationStart().get() != null) {
            startDate = Date.from(((LocalDateTime)state.getProcessIterationStart().get()).atZone(ZoneId.systemDefault()).toInstant());
            endDate = Date.from(LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant());
            interval = new Interval(startDate.getTime(), endDate.getTime());
            period = interval.toPeriod();
            ((Map)this.iterationsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_ITERATION_ELAPSED.getName(), OracleCDCSourceState.getElapsedLabel(period));
         } else {
            ((Map)this.iterationsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_ITERATION_ELAPSED.getName(), "-");
         }

         if (state.getBufferFlushStart().get() != null) {
            startDate = Date.from(((LocalDateTime)state.getBufferFlushStart().get()).atZone(ZoneId.systemDefault()).toInstant());
            endDate = Date.from(LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant());
            interval = new Interval(startDate.getTime(), endDate.getTime());
            period = interval.toPeriod();
            ((Map)this.iterationsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_ITERATION_FLUSH_STATUS.getName(), OracleCDCSourceState.getElapsedLabel(period));
         } else {
            ((Map)this.iterationsGauge.getValue()).remove(OracleCDCSourceMetricsCaption.PROCESS_ITERATION_FLUSH_STATUS.getName());
         }

         if (resetArchiveLogs) {
            ((Map<String, Object>)this.redologsGauge.getValue()).entrySet().removeIf((entry) -> {
               return ((String)entry.getKey()).startsWith(OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVE.getName());
            });
            ((Map)this.redologsGauge.getValue()).remove(OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVES_START.getName());
            ((Map)this.redologsGauge.getValue()).remove(OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVES_ELAPSED.getName());
         }

         if (!((List)state.getRedologArchiveList().get()).isEmpty()) {
            int position = 1;

            for(Iterator iterator = session.getCurrentLogList().iterator(); iterator.hasNext(); ++position) {
               RedoLog redolog = (RedoLog)iterator.next();
               ((Map)this.redologsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVE.getName() + " # " + position, redolog.getPath());
            }

            ((Map)this.redologsGauge.getValue()).put(((List)state.getRedologArchiveList().get()).size() > 1 ? OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVES_START.getName() : OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVE_START.getName(), session.getCurrentLogList().getCurrentLogListLastUpdate() != null ? OracleCDCSourceState.timeMetricsFormat.format(session.getCurrentLogList().getCurrentLogListLastUpdate()) + "  " + state.getServerTimeZone() : "-");
            if (state.getRedologArchiveListStart().get() != null) {
               startDate = Date.from(((LocalDateTime)state.getRedologArchiveListStart().get()).atZone(ZoneId.systemDefault()).toInstant());
               endDate = Date.from(LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant());
               interval = new Interval(startDate.getTime(), endDate.getTime());
               period = interval.toPeriod();
               ((Map)this.redologsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVES_ELAPSED.getName(), OracleCDCSourceState.getElapsedLabel(period));
            } else {
               ((Map)this.redologsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_REDOLOG_ARCHIVES_ELAPSED.getName(), "-");
            }
         }

         ((Map)this.redologsGauge.getValue()).put(OracleCDCSourceMetricsCaption.PROCESS_DELAY.getName(), OracleCDCSourceState.numericMetricsFormat.format(state.getProcessDelay()));
         state.setLastSnapshot(LocalDateTime.now());
      }
   }

   public Gauge getCurrentWindowGauge() {
      return this.currentWindowGauge;
   }

   private void setCurrentWindowGauge(Gauge currentWindowGauge) {
      this.currentWindowGauge = currentWindowGauge;
   }

   public Gauge getCurrentOperationGauge() {
      return this.currentOperationGauge;
   }

   private void setCurrentOperationGauge(Gauge currentOperationGauge) {
      this.currentOperationGauge = currentOperationGauge;
   }

   public Gauge getLastAcceptedOperationGauge() {
      return this.lastAcceptedOperationGauge;
   }

   private void setLastAcceptedOperationGauge(Gauge lastAcceptedOperationGauge) {
      this.lastAcceptedOperationGauge = lastAcceptedOperationGauge;
   }

   public Gauge getProcessedInputGauge() {
      return this.processedInputGauge;
   }

   private void setProcessedInputGauge(Gauge processedInputGauge) {
      this.processedInputGauge = processedInputGauge;
   }

   public Gauge getAnalyzedCountersGauge() {
      return this.analyzedCountersGauge;
   }

   private void setAnalyzedCountersGauge(Gauge analyzedCountersGauge) {
      this.analyzedCountersGauge = analyzedCountersGauge;
   }

   public Gauge getAcceptedCountersGauge() {
      return this.acceptedCountersGauge;
   }

   private void setAcceptedCountersGauge(Gauge acceptedCountersGauge) {
      this.acceptedCountersGauge = acceptedCountersGauge;
   }

   public Gauge getDiscardedCountersGauge() {
      return this.discardedCountersGauge;
   }

   private void setDiscardedCountersGauge(Gauge discardedCountersGauge) {
      this.discardedCountersGauge = discardedCountersGauge;
   }

   public Gauge getMemoryCountersGauge() {
      return this.memoryCountersGauge;
   }

   private void setMemoryCountersGauge(Gauge memoryCountersGauge) {
      this.memoryCountersGauge = memoryCountersGauge;
   }

   public Gauge getIterationsGauge() {
      return this.iterationsGauge;
   }

   private void setIterationsGauge(Gauge iterationsGauge) {
      this.iterationsGauge = iterationsGauge;
   }
}
