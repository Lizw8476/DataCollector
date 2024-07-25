package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRuleParameter;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.BigDecimalDelegate;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LocalDateTimeDelegate;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OperationStamp {
   @JsonIncluded
   private boolean initialized = false;
   @JsonIncluded
   private String transaction;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = BigDecimalDelegate.class
   )
   private BigDecimal scn;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = LocalDateTimeDelegate.class,
      parameters = {@JsonRuleParameter(
   key = "zoneId",
   name = "zoneId"
)}
   )
   private LocalDateTime timestamp;

   public boolean isInitialized() {
      return this.initialized;
   }

   public OperationStamp setInitialized(boolean initialized) {
      this.initialized = initialized;
      return this;
   }

   public String getTransaction() {
      return this.transaction;
   }

   public OperationStamp setTransaction(String transaction) {
      this.transaction = transaction;
      return this;
   }

   public BigDecimal getScn() {
      return this.scn;
   }

   public OperationStamp setScn(BigDecimal scn) {
      this.scn = scn;
      return this;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public OperationStamp setTimestamp(LocalDateTime timestamp) {
      this.timestamp = timestamp;
      return this;
   }

   public String toString() {
      return "initialized" + '=' + '\'' + this.initialized + '\'' + ',' + "transaction" + '=' + '\'' + this.transaction + '\'' + ',' + "scn" + '=' + '\'' + this.scn + '\'' + ',' + "timestamp" + '=' + '\'' + this.timestamp + '\'' + ',';
   }
}
