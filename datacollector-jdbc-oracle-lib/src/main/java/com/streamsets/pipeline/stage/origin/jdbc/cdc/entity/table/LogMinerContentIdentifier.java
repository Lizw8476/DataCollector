package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table;

import com.google.common.base.Objects;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerContentIdentifier implements Serializable {
   private final BigDecimal change;
   private final LocalDateTime timestamp;
   private final String transaction;
   private final String rowId;
   private final BigDecimal sequence;
   private final String recordSetId;

   public LogMinerContentIdentifier(BigDecimal change, LocalDateTime timestamp, String transaction, String rowId, BigDecimal sequence, String recordSetId) {
      this.change = change;
      this.timestamp = timestamp;
      this.transaction = transaction;
      this.rowId = rowId;
      this.sequence = sequence;
      this.recordSetId = recordSetId;
   }

   public BigDecimal getChange() {
      return this.change;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public String getTransaction() {
      return this.transaction;
   }

   public String getRowId() {
      return this.rowId;
   }

   public BigDecimal getSequence() {
      return this.sequence;
   }

   public String getRecordSetId() {
      return this.recordSetId;
   }

   public boolean equals(Object object) {
      if (this == object) {
         return true;
      } else if (!(object instanceof LogMinerContentIdentifier)) {
         return false;
      } else {
         LogMinerContentIdentifier that = (LogMinerContentIdentifier)object;
         return Objects.equal(this.change, that.change) && Objects.equal(this.timestamp, that.timestamp) && Objects.equal(this.transaction, that.transaction) && Objects.equal(this.rowId, that.rowId) && Objects.equal(this.sequence, that.sequence) && Objects.equal(this.recordSetId, that.recordSetId);
      }
   }

   public int hashCode() {
      return Objects.hashCode(new Object[]{this.change, this.timestamp, this.transaction, this.rowId, this.sequence, this.recordSetId});
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("change", this.change).append("timestamp", this.timestamp).append("transaction", this.transaction).append("rowId", this.rowId).append("sequence", this.sequence).append("recordSetId", this.recordSetId).toString();
   }
}
