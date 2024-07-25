package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OnlineLog {
   private BigDecimal logGroup;
   private BigDecimal logThread;
   private BigDecimal logSequence;
   private BigDecimal logBytes;
   private BigDecimal logBlockSize;
   private BigDecimal logMembers;
   private Boolean logArchived;
   private String logStatus;
   private BigDecimal logFirstChange;
   private LocalDateTime logFirstTime;
   private BigDecimal logNextChange;
   private LocalDateTime logNextTime;
   private BigDecimal logContainer;
   private BigDecimal fileGroup;
   private String fileStatus;
   private String fileType;
   private String fileMember;
   private Boolean fileRecovery;
   private String fileContainer;

   public BigDecimal getLogGroup() {
      return this.logGroup;
   }

   public void setLogGroup(BigDecimal logGroup) {
      this.logGroup = logGroup;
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

   public BigDecimal getLogMembers() {
      return this.logMembers;
   }

   public void setLogMembers(BigDecimal logMembers) {
      this.logMembers = logMembers;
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

   public BigDecimal getLogContainer() {
      return this.logContainer;
   }

   public void setLogContainer(BigDecimal logContainer) {
      this.logContainer = logContainer;
   }

   public BigDecimal getFileGroup() {
      return this.fileGroup;
   }

   public void setFileGroup(BigDecimal fileGroup) {
      this.fileGroup = fileGroup;
   }

   public String getFileStatus() {
      return this.fileStatus;
   }

   public void setFileStatus(String fileStatus) {
      this.fileStatus = fileStatus;
   }

   public String getFileType() {
      return this.fileType;
   }

   public void setFileType(String fileType) {
      this.fileType = fileType;
   }

   public String getFileMember() {
      return this.fileMember;
   }

   public void setFileMember(String fileMember) {
      this.fileMember = fileMember;
   }

   public Boolean getFileRecovery() {
      return this.fileRecovery;
   }

   public void setFileRecovery(Boolean fileRecovery) {
      this.fileRecovery = fileRecovery;
   }

   public String getFileContainer() {
      return this.fileContainer;
   }

   public void setFileContainer(String fileContainer) {
      this.fileContainer = fileContainer;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("logGroup", this.logGroup).append("logThread", this.logThread).append("logSequence", this.logSequence).append("logBytes", this.logBytes).append("logBlockSize", this.logBlockSize).append("logMembers", this.logMembers).append("logArchived", this.logArchived).append("logStatus", this.logStatus).append("logFirstChange", this.logFirstChange).append("logFirstTime", this.logFirstTime).append("logNextChange", this.logNextChange).append("logNextTime", this.logNextTime).append("logContainer", this.logContainer).append("fileGroup", this.fileGroup).append("fileStatus", this.fileStatus).append("fileType", this.fileType).append("fileMember", this.fileMember).append("fileRecovery", this.fileRecovery).append("fileContainer", this.fileContainer).toString();
   }
}
