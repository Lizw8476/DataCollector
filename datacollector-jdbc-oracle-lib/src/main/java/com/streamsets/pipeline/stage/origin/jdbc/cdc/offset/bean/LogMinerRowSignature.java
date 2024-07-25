package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerRowSignature {
   private final LocalDateTime timestamp;
   private final BigDecimal change;
   private final String recordSetId;
   private final BigDecimal sqlSequenceNumber;
   private final String rowId;
   private final String transaction;

   public LogMinerRowSignature(LogMinerContent logMinerContent) {
      this.timestamp = logMinerContent.getTimestamp();
      this.change = logMinerContent.getChange();
      this.recordSetId = logMinerContent.getRecordSetId();
      this.sqlSequenceNumber = logMinerContent.getSqlSequenceNumber();
      this.rowId = logMinerContent.getRowId();
      this.transaction = logMinerContent.getTransaction();
   }

   public BigDecimal getChange() {
      return this.change;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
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

   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else if (!(other instanceof LogMinerRowSignature)) {
         return false;
      } else {
         LogMinerRowSignature that = (LogMinerRowSignature)other;
         return Objects.equals(this.change, that.change) && Objects.equals(this.recordSetId, that.recordSetId) && Objects.equals(this.sqlSequenceNumber, that.sqlSequenceNumber) && Objects.equals(this.rowId, that.rowId) && Objects.equals(this.transaction, that.transaction);
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.change, this.recordSetId, this.sqlSequenceNumber, this.rowId, this.transaction});
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("timestamp", this.timestamp).append("change", this.change).append("recordSetId", this.recordSetId).append("sqlSequenceNumber", this.sqlSequenceNumber).append("rowId", this.rowId).append("transaction", this.transaction).toString();
   }
}
