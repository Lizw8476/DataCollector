package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.MinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.LogMinerChangeSlot;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.LogMinerFuzzyRecordSink;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueue;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class LogMinerWork extends MinerWork {
   private Optional initialUncommittedChange;
   private Optional initialCommittedChange;
   private Optional currentStartChange;
   private Optional currentStopChange;
   private Optional lastDictionaryOperation;
   private Optional lastTransactionOperation;
   private final LogMinerChangeSlot logMinerChangeSlot = new LogMinerChangeSlot();
   private final List oracleInstances = new ArrayList();
   private final List onlineLogs = new ArrayList();
   private final List standbyLogs = new ArrayList();
   private final List archivedLogs = new ArrayList();
   private final List addedOnlineLogs = new ArrayList();
   private final List addedStandbyLogs = new ArrayList();
   private final List addedArchivedLogs = new ArrayList();
   private LogMinerContentQueue logMinerResultQueueDDL;
   private LogMinerContentQueue logMinerResultQueueDML;
   private final AtomicInteger fetchRead = new AtomicInteger(0);
   private final AtomicInteger fetchReadDDL = new AtomicInteger(0);
   private final AtomicInteger fetchReadDML = new AtomicInteger(0);
   private final AtomicInteger fetchSkipped = new AtomicInteger(0);
   private final AtomicInteger fetchSkippedDDL = new AtomicInteger(0);
   private final AtomicInteger fetchSkippedDML = new AtomicInteger(0);
   private final AtomicInteger fetchOutOfOrder = new AtomicInteger(0);
   private final AtomicInteger fetchOutOfOrderDDL = new AtomicInteger(0);
   private final AtomicInteger fetchOutOfOrderDML = new AtomicInteger(0);
   private final AtomicInteger fetchWritten = new AtomicInteger(0);
   private final AtomicInteger fetchWrittenDDL = new AtomicInteger(0);
   private final AtomicInteger fetchWrittenDML = new AtomicInteger(0);
   private final AtomicLong fetchStart = new AtomicLong(0L);
   private final AtomicLong fetchEnd = new AtomicLong(0L);
   private final LogMinerFuzzyRecordSink fuzzyRecordSink = new LogMinerFuzzyRecordSink();
   private Iterator fuzzyRecordIterator;
   private Map.Entry lastFuzzyChangeSet;
   private final AtomicInteger magicLogMinerContentRetries = new AtomicInteger(0);
   private final AtomicInteger magicLogMinerContentRows = new AtomicInteger(0);

   public void reset() {
      this.magicLogMinerContentRetries.set(0);
      this.magicLogMinerContentRows.set(0);
   }

   public void anchor(BigDecimal initialUncommittedChange, BigDecimal initialCommittedChange, BigDecimal currentStartChange, BigDecimal currentStopChange) {
      this.initialUncommittedChange = Optional.ofNullable(initialUncommittedChange);
      this.initialCommittedChange = Optional.ofNullable(initialCommittedChange);
      this.currentStartChange = Optional.ofNullable(currentStartChange);
      this.currentStopChange = Optional.ofNullable(currentStopChange);
   }

   public void shift(BigDecimal currentStartChange, BigDecimal currentStopChange) {
      this.currentStartChange = Optional.ofNullable(currentStartChange);
      this.currentStopChange = Optional.ofNullable(currentStopChange);
   }

   public void clear() {
      this.onlineLogs.clear();
      this.standbyLogs.clear();
      this.archivedLogs.clear();
   }

   public void updateLogList(Optional logWork) {
      this.clear();
      if (logWork.isPresent()) {
         this.onlineLogs.addAll(((CollectLogFilesWork)logWork.get()).getOnlineLogs());
         this.standbyLogs.addAll(((CollectLogFilesWork)logWork.get()).getStandbyLogs());
         this.archivedLogs.addAll(((CollectLogFilesWork)logWork.get()).getArchivedLogs());
         this.addedOnlineLogs.clear();
         this.addedStandbyLogs.clear();
         this.addedArchivedLogs.clear();
      }

   }

   public void resetCounters() {
      this.fetchRead.set(0);
      this.fetchReadDDL.set(0);
      this.fetchReadDML.set(0);
      this.fetchSkipped.set(0);
      this.fetchSkippedDDL.set(0);
      this.fetchSkippedDDL.set(0);
      this.fetchSkippedDML.set(0);
      this.fetchOutOfOrder.set(0);
      this.fetchOutOfOrderDDL.set(0);
      this.fetchOutOfOrderDML.set(0);
      this.fetchWritten.set(0);
      this.fetchWrittenDDL.set(0);
      this.fetchWrittenDML.set(0);
      this.fetchStart.set(System.currentTimeMillis());
      this.fetchEnd.set(0L);
   }

   public Optional getInitialCommittedChange() {
      return this.initialCommittedChange;
   }

   public Optional getInitialUncommittedChange() {
      return this.initialUncommittedChange;
   }

   public Optional getCurrentStartChange() {
      return this.currentStartChange;
   }

   public Optional getCurrentStopChange() {
      return this.currentStopChange;
   }

   public LogMinerChangeSlot getLogMinerChangeSlot() {
      return this.logMinerChangeSlot;
   }

   public List getOracleInstances() {
      return this.oracleInstances;
   }

   public List getOnlineLogs() {
      return this.onlineLogs;
   }

   public List getStandbyLogs() {
      return this.standbyLogs;
   }

   public List getArchivedLogs() {
      return this.archivedLogs;
   }

   public List getAddedOnlineLogs() {
      return this.addedOnlineLogs;
   }

   public List getAddedStandbyLogs() {
      return this.addedStandbyLogs;
   }

   public List getAddedArchivedLogs() {
      return this.addedArchivedLogs;
   }

   public LogMinerContentQueue getLogMinerResultQueueDDL() {
      return this.logMinerResultQueueDDL;
   }

   public void setLogMinerResultQueueDDL(LogMinerContentQueue logMinerResultQueueDDL) {
      this.logMinerResultQueueDDL = logMinerResultQueueDDL;
   }

   public LogMinerContentQueue getLogMinerResultQueueDML() {
      return this.logMinerResultQueueDML;
   }

   public void setLogMinerResultQueueDML(LogMinerContentQueue logMinerResultQueueDML) {
      this.logMinerResultQueueDML = logMinerResultQueueDML;
   }

   public AtomicInteger getFetchRead() {
      return this.fetchRead;
   }

   public AtomicInteger getFetchReadDDL() {
      return this.fetchReadDDL;
   }

   public AtomicInteger getFetchReadDML() {
      return this.fetchReadDML;
   }

   public AtomicInteger getFetchSkipped() {
      return this.fetchSkipped;
   }

   public AtomicInteger getFetchSkippedDDL() {
      return this.fetchSkippedDDL;
   }

   public AtomicInteger getFetchSkippedDML() {
      return this.fetchSkippedDML;
   }

   public AtomicInteger getFetchOutOfOrder() {
      return this.fetchOutOfOrder;
   }

   public AtomicInteger getFetchOutOfOrderDDL() {
      return this.fetchOutOfOrderDDL;
   }

   public AtomicInteger getFetchOutOfOrderDML() {
      return this.fetchOutOfOrderDML;
   }

   public AtomicInteger getFetchWritten() {
      return this.fetchWritten;
   }

   public AtomicInteger getFetchWrittenDDL() {
      return this.fetchWrittenDDL;
   }

   public AtomicInteger getFetchWrittenDML() {
      return this.fetchWrittenDML;
   }

   public AtomicLong getFetchStart() {
      return this.fetchStart;
   }

   public AtomicLong getFetchEnd() {
      return this.fetchEnd;
   }

   public LogMinerFuzzyRecordSink getFuzzyRecordSink() {
      return this.fuzzyRecordSink;
   }

   public Iterator getFuzzyRecordIterator() {
      return this.fuzzyRecordIterator;
   }

   public void setFuzzyRecordIterator(Iterator fuzzyRecordIterator) {
      this.fuzzyRecordIterator = fuzzyRecordIterator;
   }

   public Map.Entry getLastFuzzyChangeSet() {
      return this.lastFuzzyChangeSet;
   }

   public void setLastFuzzyChangeSet(Map.Entry lastFuzzyChangeSet) {
      this.lastFuzzyChangeSet = lastFuzzyChangeSet;
   }

   public AtomicInteger getMagicLogMinerContentRetries() {
      return this.magicLogMinerContentRetries;
   }

   public AtomicInteger getMagicLogMinerContentRows() {
      return this.magicLogMinerContentRows;
   }
}
