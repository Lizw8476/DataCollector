package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogListManager;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.RedoLog;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCSourceMiningState;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.joda.time.Period;

public class OracleCDCSourceState {
   public static final DecimalFormat numericMetricsFormat;
   public static final DateTimeFormatter timeMetricsFormat;
   public static final String NOT_NECESSARY = "Not necessary";
   public static final String REQUIRED = "Required";
   public static final BigDecimal TO_MB;
   private ZoneId serverZoneId;
   private ZoneId databaseZoneId;
   private String serverTimeZone;
   private String databaseTimeZone;
   private LocalDateTime lastSnapshot = null;
   private final AtomicReference zoneId = new AtomicReference(null);
   private final AtomicReference timeZone = new AtomicReference(null);
   private final AtomicReference rulesVersion = new AtomicReference(null);
   private final AtomicBoolean honorsDST = new AtomicBoolean(false);
   private final AtomicReference windowMiningState = new AtomicReference(null);
   private final AtomicLong windowRemainingPauseTime = new AtomicLong(0L);
   private final AtomicReference windowStartTime = new AtomicReference(null);
   private final AtomicReference windowEndTime = new AtomicReference(null);
   private final AtomicLong windowStartSCN = new AtomicLong(0L);
   private final AtomicLong windowStartSequence = new AtomicLong(0L);
   private final AtomicBoolean windowCurrent = new AtomicBoolean(false);
   private final AtomicReference lastOperationTime = new AtomicReference(null);
   private final AtomicLong lastOperationSCN = new AtomicLong(0L);
   private final AtomicLong lastOperationSequence = new AtomicLong(0L);
   private final AtomicReference lastOperationTransaction = new AtomicReference("");
   private final AtomicReference currentOperationTime = new AtomicReference(null);
   private final AtomicLong currentOperationSCN = new AtomicLong(0L);
   private final AtomicLong currentOperationSequence = new AtomicLong(0L);
   private final AtomicReference currentOperationTransaction = new AtomicReference();
   private final AtomicReference currentOperationArchivingNecessary = new AtomicReference();
   private final AtomicLong recordsProcessed = new AtomicLong(0L);
   private final AtomicLong operationsProcessed = new AtomicLong(0L);
   private final AtomicLong transactionsProcessed = new AtomicLong(0L);
   private final AtomicLong operationsAnalyzedDDL = new AtomicLong(0L);
   private final AtomicLong operationsAnalyzedDML = new AtomicLong(0L);
   private final AtomicLong operationsAnalyzedTC = new AtomicLong(0L);
   private final AtomicLong transactionsAnalyzed = new AtomicLong(0L);
   private final AtomicLong operationsAcceptedDDL = new AtomicLong(0L);
   private final AtomicLong operationsAcceptedDML = new AtomicLong(0L);
   private final AtomicLong operationsAcceptedTC = new AtomicLong(0L);
   private final AtomicLong transactionsAccepted = new AtomicLong(0L);
   private final AtomicLong operationsDiscardedFilter = new AtomicLong(0L);
   private final AtomicLong operationsDiscardedAncient = new AtomicLong(0L);
   private final AtomicLong operationsDiscardedDuplicate = new AtomicLong(0L);
   private final AtomicLong operationsDiscardedRollback = new AtomicLong(0L);
   private final AtomicLong operationsDiscardedObsolete = new AtomicLong(0L);
   private final AtomicLong operationsDiscardedOverlapping = new AtomicLong(0L);
   private final AtomicLong operationsDiscardedExpired = new AtomicLong(0L);
   private final AtomicLong transactionsDiscardedExpired = new AtomicLong(0L);
   private final AtomicLong transactionsInMemory = new AtomicLong(0L);
   private final AtomicLong OperationsInMemory = new AtomicLong(0L);
   private final AtomicLong OperationsMemory = new AtomicLong(0L);
   private final AtomicLong processIteration = new AtomicLong(0L);
   private final AtomicReference processIterationStart = new AtomicReference(LocalDateTime.now());
   private final AtomicReference bufferFlushStart = new AtomicReference(null);
   private final AtomicLong processDelay = new AtomicLong(0L);
   private final AtomicReference redologArchiveList = new AtomicReference(new ArrayList());
   private final AtomicReference redologArchiveListStart = new AtomicReference(null);

   public OracleCDCSourceState(ZoneId zoneId) {
      this.initialize(zoneId);
   }

   public void initialize(ZoneId zoneId) {
      this.getWindowMiningState().set(OracleCDCSourceMiningState.ACTIVE);
      this.setDatabaseZoneId(zoneId);
      this.setServerZoneId(ZoneId.systemDefault());
   }

   public void onInitWindow(LocalDateTime startTime, LocalDateTime endTime, BigDecimal lastCommitSCN, int sequenceNumber, boolean sessionWindowInCurrent) {
      this.getProcessIteration().incrementAndGet();
      this.getProcessIterationStart().set(LocalDateTime.now());
      this.getWindowStartTime().set(startTime);
      this.getWindowEndTime().set(endTime);
      this.getWindowStartSCN().set(lastCommitSCN == null ? 0L : lastCommitSCN.longValue());
      this.getWindowStartSequence().set((long)sequenceNumber);
      this.getWindowCurrent().set(sessionWindowInCurrent);
   }

   public void onNewRecordProcessed(LogMinerRecord logMnrRecord) {
      this.getProcessDelay().set(this.getDelay(logMnrRecord.getLocalDateTime()));
      this.getRecordsProcessed().incrementAndGet();
   }

   public void onNewOperation(LogMinerRecord logMnrRecord) {
      this.getOperationsProcessed().incrementAndGet();
      this.getCurrentOperationTime().set(logMnrRecord.getLocalDateTime());
      this.getCurrentOperationSCN().set(logMnrRecord.getScn() == null ? 0L : logMnrRecord.getScn().longValue());
      this.getCurrentOperationSequence().set((long)logMnrRecord.getSequence());
      this.getCurrentOperationTransaction().set(logMnrRecord.getXID());
   }

   public void onEndOperation(BigDecimal lastCommitSCN, int sequenceNumber, String lastTxnId) {
      this.getLastOperationSCN().set(lastCommitSCN == null ? 0L : lastCommitSCN.longValue());
      this.getLastOperationSequence().set((long)sequenceNumber);
      this.getLastOperationTransaction().set(lastTxnId);
   }

   public void onSizesUpdate(long bufferedRecordsSize, long totRecs) {
      this.getTransactionsInMemory().set(bufferedRecordsSize);
      this.getOperationsInMemory().set(totRecs);
   }

   private long getDelay(LocalDateTime lastEndTime) {
      LocalDateTime dbTime = LocalDateTime.now(this.databaseZoneId);
      return this.localDateTimeToEpoch(dbTime) - this.localDateTimeToEpoch(lastEndTime);
   }

   private long localDateTimeToEpoch(LocalDateTime date) {
      return date.atZone(this.databaseZoneId).toEpochSecond();
   }

   public boolean updateRedologList(LogListManager bag, LocalDateTime redologListStart) {
      if (bag.isEmpty()) {
         ((List)this.getRedologArchiveList().get()).clear();
         this.getRedologArchiveListStart().set(null);
         return true;
      } else {
         List cachedRedologList = ((List<RedoLog>)(this.getRedologArchiveList().get())).stream().map(RedoLog::getPath).collect(Collectors.toList());
         List currentRedologList = bag.toListOfPaths();
         if (CollectionUtils.isEqualCollection(cachedRedologList, currentRedologList)) {
            if (this.getRedologArchiveListStart().get() == null) {
               this.getRedologArchiveListStart().set(redologListStart);
            }

            return false;
         } else {
            ((List)this.getRedologArchiveList().get()).clear();
            Iterator iterator = bag.iterator();

            while(iterator.hasNext()) {
               RedoLog redolog = (RedoLog)iterator.next();
               ((List)this.getRedologArchiveList().get()).add(new RedoLog(redolog));
            }

            this.getRedologArchiveListStart().set(redologListStart);
            return true;
         }
      }
   }

   public static String getLabelForTimeZoneId(ZoneId zoneId) {
      ZoneOffset zoneOffset = LocalDateTime.now().atZone(zoneId).getOffset();
      return zoneOffset.getId().replaceAll("Z", "+00:00") + " " + zoneId.getDisplayName(TextStyle.SHORT, Locale.getDefault());
   }

   public static String getElapsedLabel(Period period) {
      String label = "";
      label = addElapsedLabel(label, period.getYears(), "year");
      label = addElapsedLabel(label, period.getMonths(), "month");
      label = addElapsedLabel(label, period.getDays(), "day");
      label = addElapsedLabel(label, period.getHours(), "hour");
      label = addElapsedLabel(label, period.getMinutes(), "minute");
      label = addElapsedLabel(label, period.getSeconds(), "second");
      label = label.trim();
      if (label.isEmpty()) {
         label = "-";
      }

      return label;
   }

   private static String addElapsedLabel(String label, int elapsed, String unit) {
      label = label + (label.isEmpty() ? "" : " ") + (elapsed != 0 ? elapsed + " " + unit : "") + (elapsed > 1 ? "s" : "");
      return label;
   }

   public LocalDateTime getLastSnapshot() {
      return this.lastSnapshot;
   }

   public void setLastSnapshot(LocalDateTime lastSnapshot) {
      this.lastSnapshot = lastSnapshot;
   }

   public ZoneId getServerZoneId() {
      return this.serverZoneId;
   }

   public void setServerZoneId(ZoneId serverZoneId) {
      this.serverZoneId = serverZoneId;
   }

   public ZoneId getDatabaseZoneId() {
      return this.databaseZoneId;
   }

   public void setDatabaseZoneId(ZoneId databaseZoneId) {
      this.databaseZoneId = databaseZoneId;
   }

   public String getServerTimeZone() {
      return this.serverTimeZone;
   }

   public void setServerTimeZone(String serverTimeZone) {
      this.serverTimeZone = serverTimeZone;
   }

   public String getDatabaseTimeZone() {
      return this.databaseTimeZone;
   }

   public void setDatabaseTimeZone(String databaseTimeZone) {
      this.databaseTimeZone = databaseTimeZone;
   }

   public AtomicReference getZoneId() {
      return this.zoneId;
   }

   public AtomicReference getTimeZone() {
      return this.timeZone;
   }

   public AtomicReference getRulesVersion() {
      return this.rulesVersion;
   }

   public AtomicBoolean getHonorsDST() {
      return this.honorsDST;
   }

   public AtomicReference getWindowMiningState() {
      return this.windowMiningState;
   }

   public AtomicLong getWindowRemainingPauseTime() {
      return this.windowRemainingPauseTime;
   }

   public AtomicReference getWindowStartTime() {
      return this.windowStartTime;
   }

   public AtomicReference getWindowEndTime() {
      return this.windowEndTime;
   }

   public AtomicLong getWindowStartSCN() {
      return this.windowStartSCN;
   }

   public AtomicLong getWindowStartSequence() {
      return this.windowStartSequence;
   }

   public AtomicBoolean getWindowCurrent() {
      return this.windowCurrent;
   }

   public AtomicReference getLastOperationTime() {
      return this.lastOperationTime;
   }

   public AtomicLong getLastOperationSCN() {
      return this.lastOperationSCN;
   }

   public AtomicLong getLastOperationSequence() {
      return this.lastOperationSequence;
   }

   public AtomicReference getLastOperationTransaction() {
      return this.lastOperationTransaction;
   }

   public AtomicReference getCurrentOperationTime() {
      return this.currentOperationTime;
   }

   public AtomicLong getCurrentOperationSCN() {
      return this.currentOperationSCN;
   }

   public AtomicLong getCurrentOperationSequence() {
      return this.currentOperationSequence;
   }

   public AtomicReference getCurrentOperationTransaction() {
      return this.currentOperationTransaction;
   }

   public AtomicReference getCurrentOperationArchivingNecessary() {
      return this.currentOperationArchivingNecessary;
   }

   public AtomicLong getRecordsProcessed() {
      return this.recordsProcessed;
   }

   public AtomicLong getOperationsProcessed() {
      return this.operationsProcessed;
   }

   public AtomicLong getTransactionsProcessed() {
      return this.transactionsProcessed;
   }

   public AtomicLong getOperationsAnalyzedDDL() {
      return this.operationsAnalyzedDDL;
   }

   public AtomicLong getOperationsAnalyzedDML() {
      return this.operationsAnalyzedDML;
   }

   public AtomicLong getOperationsAnalyzedTC() {
      return this.operationsAnalyzedTC;
   }

   public AtomicLong getTransactionsAnalyzed() {
      return this.transactionsAnalyzed;
   }

   public AtomicLong getOperationsAcceptedDDL() {
      return this.operationsAcceptedDDL;
   }

   public AtomicLong getOperationsAcceptedDML() {
      return this.operationsAcceptedDML;
   }

   public AtomicLong getOperationsAcceptedTC() {
      return this.operationsAcceptedTC;
   }

   public AtomicLong getTransactionsAccepted() {
      return this.transactionsAccepted;
   }

   public AtomicLong getOperationsDiscardedFilter() {
      return this.operationsDiscardedFilter;
   }

   public AtomicLong getOperationsDiscardedAncient() {
      return this.operationsDiscardedAncient;
   }

   public AtomicLong getOperationsDiscardedDuplicate() {
      return this.operationsDiscardedDuplicate;
   }

   public AtomicLong getOperationsDiscardedRollback() {
      return this.operationsDiscardedRollback;
   }

   public AtomicLong getOperationsDiscardedObsolete() {
      return this.operationsDiscardedObsolete;
   }

   public AtomicLong getOperationsDiscardedOverlapping() {
      return this.operationsDiscardedOverlapping;
   }

   public AtomicLong getOperationsDiscardedExpired() {
      return this.operationsDiscardedExpired;
   }

   public AtomicLong getTransactionsDiscardedExpired() {
      return this.transactionsDiscardedExpired;
   }

   public AtomicLong getTransactionsInMemory() {
      return this.transactionsInMemory;
   }

   public AtomicLong getOperationsInMemory() {
      return this.OperationsInMemory;
   }

   public AtomicLong getProcessIteration() {
      return this.processIteration;
   }

   public AtomicReference getProcessIterationStart() {
      return this.processIterationStart;
   }

   public AtomicReference getBufferFlushStart() {
      return this.bufferFlushStart;
   }

   public AtomicLong getProcessDelay() {
      return this.processDelay;
   }

   public AtomicReference<RedoLog> getRedologArchiveList() {
      return this.redologArchiveList;
   }

   public AtomicReference getRedologArchiveListStart() {
      return this.redologArchiveListStart;
   }

   static {
      numericMetricsFormat = new DecimalFormat("#,###", new DecimalFormatSymbols(Locale.ENGLISH));
      timeMetricsFormat = DateTimeFormatter.ofPattern("yyyy-M-dd HH:mm:ss,SSS", Locale.ENGLISH);
      TO_MB = BigDecimal.valueOf(1048576L);
   }
}
