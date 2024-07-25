package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate.BigDecimalOffsetDelegate;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate.LocalDateTimeOffsetDelegate;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OracleCDCOriginLandmark {
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = LocalDateTimeOffsetDelegate.class
   )
   private LocalDateTime timestamp;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = BigDecimalOffsetDelegate.class
   )
   private BigDecimal change;
   @JsonIncluded
   private String recordSetId;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = BigDecimalOffsetDelegate.class
   )
   private BigDecimal sqlSequenceNumber;
   @JsonIncluded
   private String rowId;
   @JsonIncluded
   private String transaction;
   @JsonIncluded
   private OracleCDCOriginDictionary dictionary;

   public BigDecimal getChange() {
      return this.change;
   }

   public void setChange(BigDecimal change) {
      this.change = change;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(LocalDateTime timestamp) {
      this.timestamp = timestamp;
   }

   public String getRecordSetId() {
      return this.recordSetId;
   }

   public void setRecordSetId(String recordSetId) {
      this.recordSetId = recordSetId;
   }

   public BigDecimal getSqlSequenceNumber() {
      return this.sqlSequenceNumber;
   }

   public void setSqlSequenceNumber(BigDecimal sqlSequenceNumber) {
      this.sqlSequenceNumber = sqlSequenceNumber;
   }

   public String getRowId() {
      return this.rowId;
   }

   public void setRowId(String rowId) {
      this.rowId = rowId;
   }

   public String getTransaction() {
      return this.transaction;
   }

   public void setTransaction(String transaction) {
      this.transaction = transaction;
   }

   public OracleCDCOriginDictionary getDictionary() {
      return this.dictionary;
   }

   public void setDictionary(OracleCDCOriginDictionary dictionary) {
      this.dictionary = dictionary;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("timestamp", this.timestamp).append("change", this.change).append("recordSetId", this.recordSetId).append("sqlSequenceNumber", this.sqlSequenceNumber).append("rowId", this.rowId).append("transaction", this.transaction).toString();
   }
}
