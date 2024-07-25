package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerContentExtended extends LogMinerContent {
   private BigDecimal startChange;
   private BigDecimal commitChange;
   private LocalDateTime startTimestamp;
   private LocalDateTime commitTimestamp;
   private BigDecimal parentTransactionUsn;
   private BigDecimal parentTransactionSlt;
   private BigDecimal parentTransactionSqn;
   private String parentTransaction;
   private String transactionName;
   private String segmentName;
   private Short segmentType;
   private String segmentTypeName;
   private String tableSpace;
   private String osUserName;
   private String machineName;
   private BigDecimal auditSession;
   private BigDecimal sessionNumber;
   private BigDecimal sessionSerial;
   private String sessionInfo;
   private BigDecimal rbaSequence;
   private BigDecimal rbaBlock;
   private BigDecimal rbaByte;
   private BigDecimal ubaFile;
   private BigDecimal ubaBlockNumber;
   private BigDecimal ubaRecordIndex;
   private BigDecimal ubaSequenceNumber;
   private BigDecimal absoluteFileNumber;
   private BigDecimal relativeFileNumber;
   private BigDecimal dataBlock;
   private BigDecimal dataVersion;
   private BigDecimal dataObjectTablespace;
   private BigDecimal safeResumeChange;
   private BigDecimal legacyCommitChange;
   private String edition;
   private String client;
   private String containerName;
   private BigDecimal containerId;
   private BigDecimal containerDbid;
   private String containerGuid;
   private BigDecimal container;

   public BigDecimal getStartChange() {
      return this.startChange;
   }

   public void setStartChange(BigDecimal startChange) {
      this.startChange = startChange;
   }

   public BigDecimal getCommitChange() {
      return this.commitChange;
   }

   public void setCommitChange(BigDecimal commitChange) {
      this.commitChange = commitChange;
   }

   public LocalDateTime getStartTimestamp() {
      return this.startTimestamp;
   }

   public void setStartTimestamp(LocalDateTime startTimestamp) {
      this.startTimestamp = startTimestamp;
   }

   public LocalDateTime getCommitTimestamp() {
      return this.commitTimestamp;
   }

   public void setCommitTimestamp(LocalDateTime commitTimestamp) {
      this.commitTimestamp = commitTimestamp;
   }

   public BigDecimal getParentTransactionUsn() {
      return this.parentTransactionUsn;
   }

   public void setParentTransactionUsn(BigDecimal parentTransactionUsn) {
      this.parentTransactionUsn = parentTransactionUsn;
   }

   public BigDecimal getParentTransactionSlt() {
      return this.parentTransactionSlt;
   }

   public void setParentTransactionSlt(BigDecimal parentTransactionSlt) {
      this.parentTransactionSlt = parentTransactionSlt;
   }

   public BigDecimal getParentTransactionSqn() {
      return this.parentTransactionSqn;
   }

   public void setParentTransactionSqn(BigDecimal parentTransactionSqn) {
      this.parentTransactionSqn = parentTransactionSqn;
   }

   public String getParentTransaction() {
      return this.parentTransaction;
   }

   public void setParentTransaction(String parentTransaction) {
      this.parentTransaction = parentTransaction;
   }

   public String getTransactionName() {
      return this.transactionName;
   }

   public void setTransactionName(String transactionName) {
      this.transactionName = transactionName;
   }

   public String getSegmentName() {
      return this.segmentName;
   }

   public void setSegmentName(String segmentName) {
      this.segmentName = segmentName;
   }

   public Short getSegmentType() {
      return this.segmentType;
   }

   public void setSegmentType(Short segmentType) {
      this.segmentType = segmentType;
   }

   public String getSegmentTypeName() {
      return this.segmentTypeName;
   }

   public void setSegmentTypeName(String segmentTypeName) {
      this.segmentTypeName = segmentTypeName;
   }

   public String getTableSpace() {
      return this.tableSpace;
   }

   public void setTableSpace(String tableSpace) {
      this.tableSpace = tableSpace;
   }

   public String getOsUserName() {
      return this.osUserName;
   }

   public void setOsUserName(String osUserName) {
      this.osUserName = osUserName;
   }

   public String getMachineName() {
      return this.machineName;
   }

   public void setMachineName(String machineName) {
      this.machineName = machineName;
   }

   public BigDecimal getAuditSession() {
      return this.auditSession;
   }

   public void setAuditSession(BigDecimal auditSession) {
      this.auditSession = auditSession;
   }

   public BigDecimal getSessionNumber() {
      return this.sessionNumber;
   }

   public void setSessionNumber(BigDecimal sessionNumber) {
      this.sessionNumber = sessionNumber;
   }

   public BigDecimal getSessionSerial() {
      return this.sessionSerial;
   }

   public void setSessionSerial(BigDecimal sessionSerial) {
      this.sessionSerial = sessionSerial;
   }

   public String getSessionInfo() {
      return this.sessionInfo;
   }

   public void setSessionInfo(String sessionInfo) {
      this.sessionInfo = sessionInfo;
   }

   public BigDecimal getRbaSequence() {
      return this.rbaSequence;
   }

   public void setRbaSequence(BigDecimal rbaSequence) {
      this.rbaSequence = rbaSequence;
   }

   public BigDecimal getRbaBlock() {
      return this.rbaBlock;
   }

   public void setRbaBlock(BigDecimal rbaBlock) {
      this.rbaBlock = rbaBlock;
   }

   public BigDecimal getRbaByte() {
      return this.rbaByte;
   }

   public void setRbaByte(BigDecimal rbaByte) {
      this.rbaByte = rbaByte;
   }

   public BigDecimal getUbaFile() {
      return this.ubaFile;
   }

   public void setUbaFile(BigDecimal ubaFile) {
      this.ubaFile = ubaFile;
   }

   public BigDecimal getUbaBlockNumber() {
      return this.ubaBlockNumber;
   }

   public void setUbaBlockNumber(BigDecimal ubaBlockNumber) {
      this.ubaBlockNumber = ubaBlockNumber;
   }

   public BigDecimal getUbaRecordIndex() {
      return this.ubaRecordIndex;
   }

   public void setUbaRecordIndex(BigDecimal ubaRecordIndex) {
      this.ubaRecordIndex = ubaRecordIndex;
   }

   public BigDecimal getUbaSequenceNumber() {
      return this.ubaSequenceNumber;
   }

   public void setUbaSequenceNumber(BigDecimal ubaSequenceNumber) {
      this.ubaSequenceNumber = ubaSequenceNumber;
   }

   public BigDecimal getAbsoluteFileNumber() {
      return this.absoluteFileNumber;
   }

   public void setAbsoluteFileNumber(BigDecimal absoluteFileNumber) {
      this.absoluteFileNumber = absoluteFileNumber;
   }

   public BigDecimal getRelativeFileNumber() {
      return this.relativeFileNumber;
   }

   public void setRelativeFileNumber(BigDecimal relativeFileNumber) {
      this.relativeFileNumber = relativeFileNumber;
   }

   public BigDecimal getDataBlock() {
      return this.dataBlock;
   }

   public void setDataBlock(BigDecimal dataBlock) {
      this.dataBlock = dataBlock;
   }

   public BigDecimal getDataVersion() {
      return this.dataVersion;
   }

   public void setDataVersion(BigDecimal dataVersion) {
      this.dataVersion = dataVersion;
   }

   public BigDecimal getDataObjectTablespace() {
      return this.dataObjectTablespace;
   }

   public void setDataObjectTablespace(BigDecimal dataObjectTablespace) {
      this.dataObjectTablespace = dataObjectTablespace;
   }

   public BigDecimal getSafeResumeChange() {
      return this.safeResumeChange;
   }

   public void setSafeResumeChange(BigDecimal safeResumeChange) {
      this.safeResumeChange = safeResumeChange;
   }

   public BigDecimal getLegacyCommitChange() {
      return this.legacyCommitChange;
   }

   public void setLegacyCommitChange(BigDecimal legacyCommitChange) {
      this.legacyCommitChange = legacyCommitChange;
   }

   public String getEdition() {
      return this.edition;
   }

   public void setEdition(String edition) {
      this.edition = edition;
   }

   public String getClient() {
      return this.client;
   }

   public void setClient(String client) {
      this.client = client;
   }

   public String getContainerName() {
      return this.containerName;
   }

   public void setContainerName(String containerName) {
      this.containerName = containerName;
   }

   public BigDecimal getContainerId() {
      return this.containerId;
   }

   public void setContainerId(BigDecimal containerId) {
      this.containerId = containerId;
   }

   public BigDecimal getContainerDbid() {
      return this.containerDbid;
   }

   public void setContainerDbid(BigDecimal containerDbid) {
      this.containerDbid = containerDbid;
   }

   public String getContainerGuid() {
      return this.containerGuid;
   }

   public void setContainerGuid(String containerGuid) {
      this.containerGuid = containerGuid;
   }

   public BigDecimal getContainer() {
      return this.container;
   }

   public void setContainer(BigDecimal container) {
      this.container = container;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("root", super.toString()).append("startChange", this.startChange).append("commitChange", this.commitChange).append("startTimestamp", this.startTimestamp).append("commitTimestamp", this.commitTimestamp).append("parentTransactionUsn", this.parentTransactionUsn).append("parentTransactionSlt", this.parentTransactionSlt).append("parentTransactionSqn", this.parentTransactionSqn).append("parentTransaction", this.parentTransaction).append("transactionName", this.transactionName).append("segmentName", this.segmentName).append("segmentType", this.segmentType).append("segmentTypeName", this.segmentTypeName).append("tableSpace", this.tableSpace).append("osUserName", this.osUserName).append("machineName", this.machineName).append("auditSession", this.auditSession).append("sessionNumber", this.sessionNumber).append("sessionSerial", this.sessionSerial).append("sessionInfo", this.sessionInfo).append("rbaSequence", this.rbaSequence).append("rbaBlock", this.rbaBlock).append("rbaByte", this.rbaByte).append("ubaFile", this.ubaFile).append("ubaBlockNumber", this.ubaBlockNumber).append("ubaRecordIndex", this.ubaRecordIndex).append("ubaSequenceNumber", this.ubaSequenceNumber).append("absoluteFileNumber", this.absoluteFileNumber).append("relativeFileNumber", this.relativeFileNumber).append("dataBlock", this.dataBlock).append("dataVersion", this.dataVersion).append("dataObjectTablespace", this.dataObjectTablespace).append("safeResumeChange", this.safeResumeChange).append("legacyCommitChange", this.legacyCommitChange).append("edition", this.edition).append("client", this.client).append("containerName", this.containerName).append("containerId", this.containerId).append("containerDbid", this.containerDbid).append("containerGuid", this.containerGuid).append("container", this.container).toString();
   }
}
