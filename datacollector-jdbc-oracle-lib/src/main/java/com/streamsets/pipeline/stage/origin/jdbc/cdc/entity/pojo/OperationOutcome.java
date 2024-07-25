package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.api.EventRecord;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OperationOutcome {
   private final Transaction transaction;
   private final Operation operation;
   private final EventRecord event;

   public OperationOutcome(Transaction transaction) {
      this.transaction = transaction;
      this.operation = null;
      this.event = null;
   }

   public OperationOutcome(EventRecord event) {
      this.transaction = null;
      this.operation = null;
      this.event = event;
   }

   public OperationOutcome(Operation operation, EventRecord event) {
      this.transaction = null;
      this.operation = operation;
      this.event = event;
   }

   public Transaction getTransaction() {
      return this.transaction;
   }

   public Operation getOperation() {
      return this.operation;
   }

   public EventRecord getEvent() {
      return this.event;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("transaction", this.transaction).append("operation", this.operation).append("event", this.event).toString();
   }
}
