package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class StandbyLog {
   private BigDecimal logGroup;
   private BigDecimal logDatabaseId;
   private BigDecimal logThread;
   private BigDecimal logSequence;
   private BigDecimal logBytes;
   private BigDecimal logBlockSize;
   private BigDecimal logUsed;
   private Boolean logArchived;
   private String logStatus;
   private BigDecimal logFirstChange;
   private LocalDateTime logFirstTime;
   private BigDecimal logNextChange;
   private LocalDateTime logNextTime;
   private BigDecimal logLastChange;
   private LocalDateTime logLastTime;
   private String logContainer;

   public BigDecimal getLogGroup() {
      return this.logGroup;
   }

   public void setLogGroup(BigDecimal logGroup) {
      this.logGroup = logGroup;
   }

   public BigDecimal getLogDatabaseId() {
      return this.logDatabaseId;
   }

   public void setLogDatabaseId(BigDecimal logDatabaseId) {
      this.logDatabaseId = logDatabaseId;
   }

   public BigDecimal getLogThread() {
      return this.logThread;
   }

   public void setLogThread(BigDecimal logThread) {
      this.logThread = logThread;
   }

   public BigDecimal getLogSequence() {
      return this.logSequence;
   }

   public void setLogSequence(BigDecimal logSequence) {
      this.logSequence = logSequence;
   }

   public BigDecimal getLogBytes() {
      return this.logBytes;
   }

   public void setLogBytes(BigDecimal logBytes) {
      this.logBytes = logBytes;
   }

   public BigDecimal getLogBlockSize() {
      return this.logBlockSize;
   }

   public void setLogBlockSize(BigDecimal logBlockSize) {
      this.logBlockSize = logBlockSize;
   }

   public BigDecimal getLogUsed() {
      return this.logUsed;
   }

   public void setLogUsed(BigDecimal logUsed) {
      this.logUsed = logUsed;
   }

   public Boolean getLogArchived() {
      return this.logArchived;
   }

   public void setLogArchived(Boolean logArchived) {
      this.logArchived = logArchived;
   }

   public String getLogStatus() {
      return this.logStatus;
   }

   public void setLogStatus(String logStatus) {
      this.logStatus = logStatus;
   }

   public BigDecimal getLogFirstChange() {
      return this.logFirstChange;
   }

   public void setLogFirstChange(BigDecimal logFirstChange) {
      this.logFirstChange = logFirstChange;
   }

   public LocalDateTime getLogFirstTime() {
      return this.logFirstTime;
   }

   public void setLogFirstTime(LocalDateTime logFirstTime) {
      this.logFirstTime = logFirstTime;
   }

   public BigDecimal getLogNextChange() {
      return this.logNextChange;
   }

   public void setLogNextChange(BigDecimal logNextChange) {
      this.logNextChange = logNextChange;
   }

   public LocalDateTime getLogNextTime() {
      return this.logNextTime;
   }

   public void setLogNextTime(LocalDateTime logNextTime) {
      this.logNextTime = logNextTime;
   }

   public BigDecimal getLogLastChange() {
      return this.logLastChange;
   }

   public void setLogLastChange(BigDecimal logLastChange) {
      this.logLastChange = logLastChange;
   }

   public LocalDateTime getLogLastTime() {
      return this.logLastTime;
   }

   public void setLogLastTime(LocalDateTime logLastTime) {
      this.logLastTime = logLastTime;
   }

   public String getLogContainer() {
      return this.logContainer;
   }

   public void setLogContainer(String logContainer) {
      this.logContainer = logContainer;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("logGroup", this.logGroup).append("logDatabaseId", this.logDatabaseId).append("logThread", this.logThread).append("logSequence", this.logSequence).append("logBytes", this.logBytes).append("logBlockSize", this.logBlockSize).append("logUsed", this.logUsed).append("logArchived", this.logArchived).append("logStatus", this.logStatus).append("logFirstChange", this.logFirstChange).append("logFirstTime", this.logFirstTime).append("logNextChange", this.logNextChange).append("logNextTime", this.logNextTime).append("logLastChange", this.logLastChange).append("logLastTime", this.logLastTime).append("logContainer", this.logContainer).toString();
   }
}
