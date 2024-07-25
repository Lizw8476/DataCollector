package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Streams;
import com.googlecode.cqengine.attribute.Attribute;
import com.googlecode.cqengine.attribute.SimpleAttribute;
import com.googlecode.cqengine.query.option.QueryOptions;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.EvictionReason;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.TransactionStart;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.TransactionState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.TransactionStep;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginLandmark;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class Transaction {
   private String identifier;
   private BigDecimal usn;
   private BigDecimal slt;
   private BigDecimal sqn;
   private String longIdentifier;
   private String edgeIdentifier;
   private String shortIdentifier;
   private TransactionStart start;
   private TransactionState state;
   private TransactionStep step;
   private OracleCDCOriginLandmark startLandmark;
   private OracleCDCOriginLandmark commitLandmark;
   private OracleCDCOriginLandmark rollbackLandmark;
   private OracleCDCOriginLandmark operationLandmark;
   private OracleCDCOriginLandmark lastLandmark;
   private Long startMilliseconds;
   private Long commitMilliseconds;
   private Long rollbackMilliseconds;
   private Long operationMilliseconds;
   private Long lastMilliseconds;
   private final AtomicLong inserts = new AtomicLong();
   private final AtomicLong updates = new AtomicLong();
   private final AtomicLong deletes = new AtomicLong();
   private final AtomicLong lobWrites = new AtomicLong();
   private final AtomicLong lobErases = new AtomicLong();
   private final AtomicLong lobTrims = new AtomicLong();
   private final Multimap operations;
   private OracleCDCOriginOffset offset;
   private EvictionReason evictionReason = null;
   private Date evictionInstant;
   private long evictionMilliseconds;
   private final Map unmatchedRecords = new HashMap();
   public static final Attribute START_MILLISECONDS = new SimpleAttribute("startMilliseconds") {
      public Long getValue(Transaction transaction, QueryOptions queryOptions) {
         return transaction.startMilliseconds;
      }
   };
   public static final Attribute LAST_MILLISECONDS = new SimpleAttribute("lastMilliseconds") {
      public Long getValue(Transaction transaction, QueryOptions queryOptions) {
         return transaction.lastMilliseconds;
      }
   };

   public Transaction(OracleCDCOriginRealm realm, LogMinerRecord record) {
      this.setIdentifier(record.getRow().getTransaction());
      this.setUsn(record.getRow().getTransactionUsn());
      this.setSlt(record.getRow().getTransactionSlt());
      this.setSqn(record.getRow().getTransactionSqn());
      this.setLongIdentifier(String.format("%s.%s.%s", record.getRow().getTransactionUsn().toPlainString(), record.getRow().getTransactionSlt().toPlainString(), record.getRow().getTransactionSqn().toPlainString()));
      this.setEdgeIdentifier(String.format("%s.%s.4294967295", record.getRow().getTransactionUsn().toPlainString(), record.getRow().getTransactionSlt().toPlainString()));
      this.setShortIdentifier(String.format("%s.%s", record.getRow().getTransactionUsn().toPlainString(), record.getRow().getTransactionSlt().toPlainString()));
      if (record.getRow().getOperationCode() == 6) {
         this.setStart(TransactionStart.EXPLICIT);
      } else {
         this.setStart(TransactionStart.IMPLICIT);
      }

      this.setState(TransactionState.RUNNING);
      this.setStep(TransactionStep.START);
      this.setStartLandmark(record.getRow());
      this.operations = LinkedListMultimap.create();
   }

   public Transaction relocate(Transaction transaction) {
      this.setIdentifier(transaction.getIdentifier());
      this.setUsn(transaction.getUsn());
      this.setSlt(transaction.getSlt());
      this.setSqn(transaction.getSqn());
      this.setLongIdentifier(transaction.getLongIdentifier());
      this.setEdgeIdentifier(transaction.getEdgeIdentifier());
      this.setShortIdentifier(transaction.getShortIdentifier());
      return this;
   }

   public void calibrate() {
      this.stream().forEach((operation) -> {
         operation.getRecord().getRow().setTransaction(this.getIdentifier());
         operation.getRecord().getRow().setTransactionUsn(this.getUsn());
         operation.getRecord().getRow().setTransactionSlt(this.getSlt());
         operation.getRecord().getRow().setTransactionSqn(this.getSqn());
      });
   }

   public int clear() {
      int size = this.operations.size();
      this.operations.clear();
      return size;
   }

   public int evict(EvictionReason reason) {
      this.state = TransactionState.EVICTED;
      this.evictionReason = reason;
      this.evictionInstant = new Date();
      this.evictionMilliseconds = this.evictionInstant.getTime();
      return this.operations.size();
   }

   private OracleCDCOriginLandmark buildLandmark(LogMinerContent logMinerContent) {
      OracleCDCOriginLandmark landmark = new OracleCDCOriginLandmark();
      landmark.setTimestamp(logMinerContent.getTimestamp());
      landmark.setChange(logMinerContent.getChange());
      landmark.setRecordSetId(logMinerContent.getRecordSetId());
      landmark.setSqlSequenceNumber(logMinerContent.getSqlSequenceNumber());
      landmark.setRowId(logMinerContent.getRowId());
      landmark.setTransaction(logMinerContent.getTransaction());
      return landmark;
   }

   public String getIdentifier() {
      return this.identifier;
   }

   private Transaction setIdentifier(String identifier) {
      this.identifier = identifier;
      return this;
   }

   public String getLongIdentifier() {
      return this.longIdentifier;
   }

   public BigDecimal getUsn() {
      return this.usn;
   }

   private Transaction setUsn(BigDecimal usn) {
      this.usn = usn;
      return this;
   }

   public BigDecimal getSlt() {
      return this.slt;
   }

   private Transaction setSlt(BigDecimal slt) {
      this.slt = slt;
      return this;
   }

   public BigDecimal getSqn() {
      return this.sqn;
   }

   private Transaction setSqn(BigDecimal sqn) {
      this.sqn = sqn;
      return this;
   }

   private void setLongIdentifier(String longIdentifier) {
      this.longIdentifier = longIdentifier;
   }

   public String getEdgeIdentifier() {
      return this.edgeIdentifier;
   }

   private void setEdgeIdentifier(String edgeIdentifier) {
      this.edgeIdentifier = edgeIdentifier;
   }

   public String getShortIdentifier() {
      return this.shortIdentifier;
   }

   private void setShortIdentifier(String shortIdentifier) {
      this.shortIdentifier = shortIdentifier;
   }

   public TransactionStart getStart() {
      return this.start;
   }

   private Transaction setStart(TransactionStart start) {
      this.start = start;
      return this;
   }

   public TransactionState getState() {
      return this.state;
   }

   public Transaction setState(TransactionState state) {
      this.state = state;
      return this;
   }

   public TransactionStep getStep() {
      return this.step;
   }

   public Transaction setStep(TransactionStep step) {
      this.step = step;
      return this;
   }

   public OracleCDCOriginLandmark getStartLandmark() {
      return this.startLandmark;
   }

   private void setStartLandmark(OracleCDCOriginLandmark startLandmark) {
      this.startLandmark = startLandmark;
   }

   public Transaction setStartLandmark(LogMinerContent logMinerContent) {
      this.startLandmark = this.buildLandmark(logMinerContent);
      this.setStartMilliseconds(this.startLandmark.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
      this.setLastLandmark(logMinerContent);
      return this;
   }

   public OracleCDCOriginLandmark getCommitLandmark() {
      return this.commitLandmark;
   }

   public void setCommitLandmark(OracleCDCOriginLandmark commitLandmark) {
      this.commitLandmark = commitLandmark;
   }

   public Transaction setCommitLandmark(LogMinerContent logMinerContent) {
      this.commitLandmark = this.buildLandmark(logMinerContent);
      this.setCommitMilliseconds(this.commitLandmark.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
      this.setLastLandmark(logMinerContent);
      Optional lastOperation = this.last();
      if (lastOperation.isPresent()) {
         ((Operation)lastOperation.get()).commit(this.commitLandmark);
      }

      return this;
   }

   public OracleCDCOriginLandmark getRollbackLandmark() {
      return this.rollbackLandmark;
   }

   public void setRollbackLandmark(OracleCDCOriginLandmark rollbackLandmark) {
      this.rollbackLandmark = rollbackLandmark;
   }

   public Transaction setRollbackLandmark(LogMinerContent logMinerContent) {
      this.rollbackLandmark = this.buildLandmark(logMinerContent);
      this.setRollbackMilliseconds(this.rollbackLandmark.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
      this.setLastLandmark(logMinerContent);
      return this;
   }

   public OracleCDCOriginLandmark getOperationLandmark() {
      return this.operationLandmark;
   }

   public void setOperationLandmark(OracleCDCOriginLandmark operationLandmark) {
      this.operationLandmark = operationLandmark;
   }

   public Transaction setOperationLandmark(LogMinerContent logMinerContent) {
      this.operationLandmark = this.buildLandmark(logMinerContent);
      this.setOperationMilliseconds(this.operationLandmark.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
      this.setLastLandmark(logMinerContent);
      return this;
   }

   public OracleCDCOriginLandmark getLastLandmark() {
      return this.lastLandmark;
   }

   private void setLastLandmark(OracleCDCOriginLandmark lastLandmark) {
      this.lastLandmark = lastLandmark;
   }

   private Transaction setLastLandmark(LogMinerContent logMinerContent) {
      this.lastLandmark = this.buildLandmark(logMinerContent);
      this.setLastMilliseconds(this.lastLandmark.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
      return this;
   }

   public Long getStartMilliseconds() {
      return this.startMilliseconds;
   }

   private Transaction setStartMilliseconds(Long startMilliseconds) {
      this.startMilliseconds = startMilliseconds;
      return this;
   }

   public Long getCommitMilliseconds() {
      return this.commitMilliseconds;
   }

   private Transaction setCommitMilliseconds(Long commitMilliseconds) {
      this.commitMilliseconds = commitMilliseconds;
      return this;
   }

   public Long getRollbackMilliseconds() {
      return this.rollbackMilliseconds;
   }

   private Transaction setRollbackMilliseconds(Long rollbackMilliseconds) {
      this.rollbackMilliseconds = rollbackMilliseconds;
      return this;
   }

   public Long getOperationMilliseconds() {
      return this.operationMilliseconds;
   }

   private Transaction setOperationMilliseconds(Long operationMilliseconds) {
      this.operationMilliseconds = operationMilliseconds;
      return this;
   }

   public Long getLastMilliseconds() {
      return this.lastMilliseconds;
   }

   private void setLastMilliseconds(Long lastMilliseconds) {
      this.lastMilliseconds = lastMilliseconds;
   }

   public AtomicLong getInserts() {
      return this.inserts;
   }

   public AtomicLong getUpdates() {
      return this.updates;
   }

   public AtomicLong getDeletes() {
      return this.deletes;
   }

   public AtomicLong getLobWrites() {
      return this.lobWrites;
   }

   public AtomicLong getLobErases() {
      return this.lobErases;
   }

   public AtomicLong getLobTrims() {
      return this.lobTrims;
   }

   public OracleCDCOriginOffset getOffset() {
      return this.offset;
   }

   public void setOffset(OracleCDCOriginOffset offset) {
      this.offset = offset;
   }

   public EvictionReason getEvictionReason() {
      return this.evictionReason;
   }

   public Date getEvictionInstant() {
      return this.evictionInstant;
   }

   public long getEvictionMilliseconds() {
      return this.evictionMilliseconds;
   }

   public boolean add(Operation operation) {
      return this.operations.put(operation.getQualifier(), operation);
   }

   public boolean remove(Operation operation) {
      return this.operations.get(operation.getQualifier()).remove(operation);
   }

   public Operation lookupOperation(LogMinerRecord record) {
      Operation operation = null;
      Collection result = this.operations.get(record.getQualifier());
      if (!result.isEmpty()) {
         Optional optional = result.stream().skip((long)(result.size() - 1)).findFirst();
         operation = optional.isPresent() ? (Operation)optional.get() : null;
      }

      return operation;
   }

   public long size() {
      return (long)this.operations.size();
   }

   public long evicted() {
      return this.inserts.get() + this.updates.get() + this.deletes.get() + this.lobWrites.get() + this.lobErases.get() + this.lobTrims.get();
   }

   public boolean isEmpty() {
      return this.operations.isEmpty();
   }

   public Stream stream() {
      return this.operations.values().stream();
   }

   private Optional last() {
      return Streams.findLast(this.operations.values().stream());
   }

   public void dump() {
      LogVault.error((String)"Dumping transaction summary: {}", (Object)this.toString());
      LogVault.error("Dumping transaction contents...");
      this.stream().forEach((operation) -> {
         LogVault.error((String)"Dump of transaction operation: < {} >", (Object)operation.toString());
      });
      LogVault.error("Dump of transaction contents finished.");
   }

   public void saveUnmatchedRecord(LogMinerRecord record, OracleCDCOriginError error) {
      this.unmatchedRecords.put(record, error);
   }

   public boolean hasUnmatchedRecords() {
      return !this.unmatchedRecords.isEmpty();
   }

   public void reportUnmatchedRecords() {
      LogVault.error((String)"Reporting transaction summary: {}", (Object)this.toString());
      LogVault.error("Reporting transaction unmatched records...");
      this.unmatchedRecords.forEach((record, error) -> {
         LogVault.error("Reporting of unmatched record: < {} > - {} - {}", record.toString(), error.getCode(), error.getMessage());
      });
      LogVault.error("Reporting of transaction unmatched records finished.");
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("identifier", this.identifier).append("usn", this.usn).append("slt", this.slt).append("sqn", this.sqn).append("longIdentifier", this.longIdentifier).append("edgeIdentifier", this.edgeIdentifier).append("shortIdentifier", this.shortIdentifier).append("start", this.start).append("state", this.state).append("step", this.step).append("startLandmark", this.startLandmark).append("commitLandmark", this.commitLandmark).append("rollbackLandmark", this.rollbackLandmark).append("operationLandmark", this.operationLandmark).append("lastLandmark", this.lastLandmark).append("startMilliseconds", this.startMilliseconds).append("commitMilliseconds", this.commitMilliseconds).append("rollbackMilliseconds", this.rollbackMilliseconds).append("operationMilliseconds", this.operationMilliseconds).append("lastMilliseconds", this.lastMilliseconds).append("operations count", this.operations.size()).toString();
   }

   public String toShortString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("identifier", this.identifier).append("usn", this.usn).append("slt", this.slt).append("sqn", this.sqn).append("longIdentifier", this.longIdentifier).append("edgeIdentifier", this.edgeIdentifier).append("shortIdentifier", this.shortIdentifier).toString();
   }
}
