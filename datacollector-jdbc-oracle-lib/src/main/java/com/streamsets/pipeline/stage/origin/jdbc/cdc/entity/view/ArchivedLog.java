package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class ArchivedLog {
   private BigDecimal logRecord;
   private BigDecimal logStamp;
   private String logName;
   private BigDecimal logDestination;
   private BigDecimal logThread;
   private BigDecimal logSequence;
   private BigDecimal logResetlogChange;
   private LocalDateTime logResetlogTime;
   private BigDecimal logResetlogId;
   private BigDecimal logFirstChange;
   private LocalDateTime logFirstTime;
   private BigDecimal logNextChange;
   private LocalDateTime logNextTime;
   private BigDecimal logBlocks;
   private BigDecimal logBlockSize;
   private String logCreator;
   private String logRegistrar;
   private Boolean logStandbyDestination;
   private Boolean logArchived;
   private String logApplied;
   private Boolean logDeleted;
   private String logStatus;
   private LocalDateTime logCompletionTime;
   private Boolean logDictionaryBegin;
   private Boolean logDictionaryEnd;
   private Boolean logEndOfRedo;
   private BigDecimal logBackupCount;
   private BigDecimal logArchivalThread;
   private BigDecimal logActivation;
   private Boolean logRecoveryDestinationFile;
   private Boolean logCompressed;
   private Boolean logFal;
   private String logEndOfRedoType;
   private Boolean logBackedByVss;
   private BigDecimal logContainer;

   public BigDecimal getLogRecord() {
      return this.logRecord;
   }

   public void setLogRecord(BigDecimal logRecord) {
      this.logRecord = logRecord;
   }

   public BigDecimal getLogStamp() {
      return this.logStamp;
   }

   public void setLogStamp(BigDecimal logStamp) {
      this.logStamp = logStamp;
   }

   public String getLogName() {
      return this.logName;
   }

   public void setLogName(String logName) {
      this.logName = logName;
   }

   public BigDecimal getLogDestination() {
      return this.logDestination;
   }

   public void setLogDestination(BigDecimal logDestination) {
      this.logDestination = logDestination;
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

   public BigDecimal getLogResetlogChange() {
      return this.logResetlogChange;
   }

   public void setLogResetlogChange(BigDecimal logResetlogChange) {
      this.logResetlogChange = logResetlogChange;
   }

   public LocalDateTime getLogResetlogTime() {
      return this.logResetlogTime;
   }

   public void setLogResetlogTime(LocalDateTime logResetlogTime) {
      this.logResetlogTime = logResetlogTime;
   }

   public BigDecimal getLogResetlogId() {
      return this.logResetlogId;
   }

   public void setLogResetlogId(BigDecimal logResetlogId) {
      this.logResetlogId = logResetlogId;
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

   public BigDecimal getLogBlocks() {
      return this.logBlocks;
   }

   public void setLogBlocks(BigDecimal logBlocks) {
      this.logBlocks = logBlocks;
   }

   public BigDecimal getLogBlockSize() {
      return this.logBlockSize;
   }

   public void setLogBlockSize(BigDecimal logBlockSize) {
      this.logBlockSize = logBlockSize;
   }

   public String getLogCreator() {
      return this.logCreator;
   }

   public void setLogCreator(String logCreator) {
      this.logCreator = logCreator;
   }

   public String getLogRegistrar() {
      return this.logRegistrar;
   }

   public void setLogRegistrar(String logRegistrar) {
      this.logRegistrar = logRegistrar;
   }

   public Boolean getLogStandbyDestination() {
      return this.logStandbyDestination;
   }

   public void setLogStandbyDestination(Boolean logStandbyDestination) {
      this.logStandbyDestination = logStandbyDestination;
   }

   public Boolean getLogArchived() {
      return this.logArchived;
   }

   public void setLogArchived(Boolean logArchived) {
      this.logArchived = logArchived;
   }

   public String getLogApplied() {
      return this.logApplied;
   }

   public void setLogApplied(String logApplied) {
      this.logApplied = logApplied;
   }

   public Boolean getLogDeleted() {
      return this.logDeleted;
   }

   public void setLogDeleted(Boolean logDeleted) {
      this.logDeleted = logDeleted;
   }

   public String getLogStatus() {
      return this.logStatus;
   }

   public void setLogStatus(String logStatus) {
      this.logStatus = logStatus;
   }

   public LocalDateTime getLogCompletionTime() {
      return this.logCompletionTime;
   }

   public void setLogCompletionTime(LocalDateTime logCompletionTime) {
      this.logCompletionTime = logCompletionTime;
   }

   public Boolean getLogDictionaryBegin() {
      return this.logDictionaryBegin;
   }

   public void setLogDictionaryBegin(Boolean logDictionaryBegin) {
      this.logDictionaryBegin = logDictionaryBegin;
   }

   public Boolean getLogDictionaryEnd() {
      return this.logDictionaryEnd;
   }

   public void setLogDictionaryEnd(Boolean logDictionaryEnd) {
      this.logDictionaryEnd = logDictionaryEnd;
   }

   public Boolean getLogEndOfRedo() {
      return this.logEndOfRedo;
   }

   public void setLogEndOfRedo(Boolean logEndOfRedo) {
      this.logEndOfRedo = logEndOfRedo;
   }

   public BigDecimal getLogBackupCount() {
      return this.logBackupCount;
   }

   public void setLogBackupCount(BigDecimal logBackupCount) {
      this.logBackupCount = logBackupCount;
   }

   public BigDecimal getLogArchivalThread() {
      return this.logArchivalThread;
   }

   public void setLogArchivalThread(BigDecimal logArchivalThread) {
      this.logArchivalThread = logArchivalThread;
   }

   public BigDecimal getLogActivation() {
      return this.logActivation;
   }

   public void setLogActivation(BigDecimal logActivation) {
      this.logActivation = logActivation;
   }

   public Boolean getLogRecoveryDestinationFile() {
      return this.logRecoveryDestinationFile;
   }

   public void setLogRecoveryDestinationFile(Boolean logRecoveryDestinationFile) {
      this.logRecoveryDestinationFile = logRecoveryDestinationFile;
   }

   public Boolean getLogCompressed() {
      return this.logCompressed;
   }

   public void setLogCompressed(Boolean logCompressed) {
      this.logCompressed = logCompressed;
   }

   public Boolean getLogFal() {
      return this.logFal;
   }

   public void setLogFal(Boolean logFal) {
      this.logFal = logFal;
   }

   public String getLogEndOfRedoType() {
      return this.logEndOfRedoType;
   }

   public void setLogEndOfRedoType(String logEndOfRedoType) {
      this.logEndOfRedoType = logEndOfRedoType;
   }

   public Boolean getLogBackedByVss() {
      return this.logBackedByVss;
   }

   public void setLogBackedByVss(Boolean logBackedByVss) {
      this.logBackedByVss = logBackedByVss;
   }

   public BigDecimal getLogContainer() {
      return this.logContainer;
   }

   public void setLogContainer(BigDecimal logContainer) {
      this.logContainer = logContainer;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("logRecord", this.logRecord).append("logStamp", this.logStamp).append("logName", this.logName).append("logDestination", this.logDestination).append("logThread", this.logThread).append("logSequence", this.logSequence).append("logResetlogChange", this.logResetlogChange).append("logResetlogTime", this.logResetlogTime).append("logResetlogId", this.logResetlogId).append("logFirstChange", this.logFirstChange).append("logFirstTime", this.logFirstTime).append("logNextChange", this.logNextChange).append("logNextTime", this.logNextTime).append("logBlocks", this.logBlocks).append("logBlockSize", this.logBlockSize).append("logCreator", this.logCreator).append("logRegistrar", this.logRegistrar).append("logStandbyDestination", this.logStandbyDestination).append("logArchived", this.logArchived).append("logApplied", this.logApplied).append("logDeleted", this.logDeleted).append("logStatus", this.logStatus).append("logCompletionTime", this.logCompletionTime).append("logDictionaryBegin", this.logDictionaryBegin).append("logDictionaryEnd", this.logDictionaryEnd).append("logEndOfRedo", this.logEndOfRedo).append("logBackupCount", this.logBackupCount).append("logArchivalThread", this.logArchivalThread).append("logActivation", this.logActivation).append("logRecoveryDestinationFile", this.logRecoveryDestinationFile).append("logCompressed", this.logCompressed).append("logFal", this.logFal).append("logEndOfRedoType", this.logEndOfRedoType).append("logBackedByVss", this.logBackedByVss).append("logContainer", this.logContainer).toString();
   }
}
