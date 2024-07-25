package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class LogMinerRecord implements Serializable {
   private final BigDecimal scn;
   private final String userName;
   private final short operationCode;
   private final String timestamp;
   private final LocalDateTime localDateTime;
   private final String sqlRedo;
   private final String tableName;
   private final BigDecimal commitSCN;
   private final int sequence;
   private final long xidusn;
   private final String xidslt;
   private final String xidsqn;
   private final String rsId;
   private final Object ssn;
   private final String segOwner;
   private final int rollback;
   private final String rowId;
   private final boolean endOfRecord;
   private final BigDecimal redoValue;
   private final BigDecimal undoValue;
   private final Timestamp precisionTimestamp;
   private final BigDecimal srcConUid;

   public LogMinerRecord(BigDecimal scn, String userName, short operationCode, String timestamp, String sqlRedo, String tableName, BigDecimal commitSCN, int sequence, long xidusn, String xidslt, String xidsqn, String rsId, Object ssn, String segOwner, int rollback, String rowId, boolean endOfRecord, BigDecimal redoValue, BigDecimal undoValue, Timestamp precisionTimestamp, BigDecimal srcConUid) {
      this.scn = scn;
      this.userName = userName;
      this.operationCode = operationCode;
      this.timestamp = timestamp;
      this.localDateTime = Timestamp.valueOf(timestamp).toLocalDateTime();
      this.sqlRedo = sqlRedo == null ? "" : sqlRedo;
      this.tableName = tableName;
      this.commitSCN = commitSCN;
      this.sequence = sequence;
      this.xidusn = xidusn;
      this.xidslt = xidslt;
      this.xidsqn = xidsqn;
      this.rsId = rsId;
      this.ssn = ssn;
      this.segOwner = segOwner;
      this.rollback = rollback;
      this.rowId = rowId;
      this.endOfRecord = endOfRecord;
      this.redoValue = redoValue;
      this.undoValue = undoValue;
      this.precisionTimestamp = precisionTimestamp;
      this.srcConUid = srcConUid;
   }

   public BigDecimal getScn() {
      return this.scn;
   }

   public String getUserName() {
      return this.userName;
   }

   public short getOperationCode() {
      return this.operationCode;
   }

   public String getTimestamp() {
      return this.timestamp;
   }

   public LocalDateTime getLocalDateTime() {
      return this.localDateTime;
   }

   public String getSqlRedo() {
      return this.sqlRedo;
   }

   public String getTableName() {
      return this.tableName;
   }

   public BigDecimal getCommitSCN() {
      return this.commitSCN;
   }

   public int getSequence() {
      return this.sequence;
   }

   public long getXIDUSN() {
      return this.xidusn;
   }

   public String getXIDSLT() {
      return this.xidslt;
   }

   public String getXIDSQN() {
      return this.xidsqn;
   }

   public String getXID() {
      return Utils.format("{}.{}.{}", new Object[]{this.getXIDUSN(), this.getXIDSLT(), this.getXIDSQN()});
   }

   public String getRsId() {
      return this.rsId;
   }

   public Object getSsn() {
      return this.ssn;
   }

   public String getSegOwner() {
      return this.segOwner;
   }

   public int getRollback() {
      return this.rollback;
   }

   public String getRowId() {
      return this.rowId;
   }

   public boolean isEndOfRecord() {
      return this.endOfRecord;
   }

   public BigDecimal getRedoValue() {
      return this.redoValue;
   }

   public BigDecimal getUndoValue() {
      return this.undoValue;
   }

   public Timestamp getPrecisionTimestamp() {
      return this.precisionTimestamp;
   }

   public BigDecimal getSrcConUid() {
      return this.srcConUid;
   }

   public String toString() {
      return "LogMinerRecord {rollback=" + this.rollback + " - endOfRecord=" + this.endOfRecord + " - xidusn=" + this.xidusn + " - xidslt=" + this.xidslt + " - xidsqn=" + this.xidsqn + " - scn=" + this.scn + " - commitSCN=" + this.commitSCN + " - sequence=" + this.sequence + " - ssn=" + this.ssn + " - rsId=" + this.rsId + " - operationCode=" + this.operationCode + " - rowId=" + this.rowId + " - timestamp=" + this.timestamp + " - localDateTime=" + this.localDateTime + " - segOwner=" + this.segOwner + " - tableName=" + this.tableName + " - userName=" + this.userName + " - sqlRedo=" + this.sqlRedo + " - redoValue=" + this.redoValue + " - undoValue=" + this.undoValue + " - precisionTimestamp=" + this.precisionTimestamp + " - srcConUid=" + this.srcConUid + " - }";
   }
}
