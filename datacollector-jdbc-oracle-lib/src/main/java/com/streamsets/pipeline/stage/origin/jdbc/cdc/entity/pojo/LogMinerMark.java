package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginLandmark;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerMark {
   private final boolean allowSame;
   private LocalDateTime timestamp;
   private BigDecimal change;
   private String recordSetId;
   private BigDecimal sqlSequenceNumber;
   private String rowId;
   private String transaction;
   private boolean crossed;

   public LogMinerMark(boolean allowSame) {
      this.crossed = false;
      this.allowSame = allowSame;
   }

   public LogMinerMark(OracleCDCOriginLandmark landmark, boolean allowSame) {
      this(allowSame);
      this.timestamp = landmark.getTimestamp();
      this.change = landmark.getChange();
      this.recordSetId = landmark.getRecordSetId();
      this.sqlSequenceNumber = landmark.getSqlSequenceNumber();
      this.rowId = landmark.getRowId();
      this.transaction = landmark.getTransaction();
   }

   public void fromLogMinerMark(LogMinerMark landmark) {
      this.timestamp = landmark.getTimestamp();
      this.change = landmark.getChange();
      this.recordSetId = landmark.getRecordSetId();
      this.sqlSequenceNumber = landmark.getSqlSequenceNumber();
      this.rowId = landmark.getRowId();
      this.transaction = landmark.getTransaction();
      this.crossed = landmark.isCrossed();
   }

   public void rewind() {
      this.crossed = false;
   }

   public boolean after(BigDecimal change, String recordSetId, BigDecimal sqlSequenceNumber, String rowId) {
      return !this.before(change, recordSetId, sqlSequenceNumber, rowId);
   }

   public boolean before(BigDecimal change, String recordSetId, BigDecimal sqlSequenceNumber, String rowId) {
      if (LogVault.isTraceEnabled(LogVault.$offset)) {
         LogVault.trace(LogVault.$offset, "Comparing h: {} a: {} x: {} c: {} s: {} q: {} r: {} to c: {} s: {} q: {} r: {}", this.hashCode(), this.allowSame, this.crossed, this.change, this.recordSetId, this.sqlSequenceNumber, this.rowId, change, recordSetId, sqlSequenceNumber, rowId);
      }

      boolean check = false;
      if (this.crossed) {
         check = true;
      } else if (this.change.compareTo(change) < 0) {
         check = true;
      } else if (this.change.compareTo(change) == 0) {
         if (this.recordSetId.equals(recordSetId) && this.sqlSequenceNumber.compareTo(sqlSequenceNumber) == 0 && this.rowId.equals(rowId)) {
            check = this.allowSame;
            this.crossed = true;
         } else {
            check = true;
         }
      } else {
         check = false;
      }

      if (LogVault.isTraceEnabled(LogVault.$offset)) {
         LogVault.trace(LogVault.$offset, "Result <{}> h: {} a: {} x: {} c: {} s: {} q: {} r: {} to c: {} s: {} q: {} r: {}", check, this.hashCode(), this.allowSame, this.crossed, this.change, this.recordSetId, this.sqlSequenceNumber, this.rowId, change, recordSetId, sqlSequenceNumber, rowId);
      }

      return check;
   }

   public boolean isAllowSame() {
      return this.allowSame;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public BigDecimal getChange() {
      return this.change;
   }

   public String getRecordSetId() {
      return this.recordSetId;
   }

   public BigDecimal getSqlSequenceNumber() {
      return this.sqlSequenceNumber;
   }

   public String getRowId() {
      return this.rowId;
   }

   public String getTransaction() {
      return this.transaction;
   }

   public boolean isCrossed() {
      return this.crossed;
   }

   public void set(LocalDateTime timestamp, BigDecimal change, String recordSetId, BigDecimal sqlSequenceNumber, String rowId) {
      this.timestamp = timestamp;
      this.change = change;
      this.recordSetId = recordSetId;
      this.sqlSequenceNumber = sqlSequenceNumber;
      this.rowId = rowId;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("allowSame", this.allowSame).append("timestamp", this.timestamp).append("change", this.change).append("recordSetId", this.recordSetId).append("sqlSequenceNumber", this.sqlSequenceNumber).append("rowId", this.rowId).append("transaction", this.transaction).append("crossed", this.crossed).toString();
   }
}
