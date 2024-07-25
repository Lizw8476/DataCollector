package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LatencyState {
   private BigDecimal databaseCurrentChange;
   private LocalDateTime databaseCurrentInstant;
   private BigDecimal databaseAvailableChange;
   private LocalDateTime databaseAvailableInstant;

   public void normalize() {
      if (this.databaseCurrentChange != null && this.databaseAvailableChange != null && this.databaseAvailableChange.compareTo(this.databaseCurrentChange) > 0) {
         this.databaseAvailableChange = this.databaseCurrentChange;
      }

      if (this.databaseCurrentInstant != null && this.databaseAvailableInstant != null && this.databaseAvailableInstant.isAfter(this.databaseCurrentInstant)) {
         this.databaseAvailableInstant = this.databaseCurrentInstant;
      }

   }

   public BigDecimal getDatabaseCurrentChange() {
      return this.databaseCurrentChange;
   }

   public void setDatabaseCurrentChange(BigDecimal databaseCurrentChange) {
      this.databaseCurrentChange = databaseCurrentChange;
   }

   public LocalDateTime getDatabaseCurrentInstant() {
      return this.databaseCurrentInstant;
   }

   public void setDatabaseCurrentInstant(LocalDateTime databaseCurrentInstant) {
      this.databaseCurrentInstant = databaseCurrentInstant;
   }

   public BigDecimal getDatabaseAvailableChange() {
      return this.databaseAvailableChange;
   }

   public void setDatabaseAvailableChange(BigDecimal databaseAvailableChange) {
      this.databaseAvailableChange = databaseAvailableChange;
   }

   public LocalDateTime getDatabaseAvailableInstant() {
      return this.databaseAvailableInstant;
   }

   public void setDatabaseAvailableInstant(LocalDateTime databaseAvailableInstant) {
      this.databaseAvailableInstant = databaseAvailableInstant;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("databaseCurrentChange", this.databaseCurrentChange).append("databaseCurrentInstant", this.databaseCurrentInstant).append("databaseAvailableChange", this.databaseAvailableChange).append("databaseAvailableInstant", this.databaseAvailableInstant).toString();
   }
}
