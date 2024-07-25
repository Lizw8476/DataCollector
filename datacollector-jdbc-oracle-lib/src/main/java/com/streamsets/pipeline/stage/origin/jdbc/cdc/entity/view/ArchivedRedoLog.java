package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class ArchivedRedoLog {
   private BigDecimal record;
   private BigDecimal stamp;
   private String name;
   private BigDecimal destination;
   private BigDecimal thread;
   private BigDecimal sequence;
   private BigDecimal resetlogChange;
   private LocalDateTime resetlogTime;
   private BigDecimal resetlogId;
   private BigDecimal firstChange;
   private LocalDateTime firstTime;
   private BigDecimal nextChange;
   private LocalDateTime nextTime;
   private BigDecimal blocks;
   private BigDecimal blockSize;
   private String creator;
   private String registrar;
   private Boolean standbyDestination;
   private Boolean archived;
   private String applied;
   private Boolean deleted;
   private String status;
   private LocalDateTime completionTime;
   private Boolean dictionaryBegin;
   private Boolean dictionaryEnd;
   private Boolean endOfRedo;
   private BigDecimal backupCount;
   private BigDecimal archivalThread;
   private BigDecimal activation;
   private Boolean recoveryDestinationFile;
   private Boolean compressed;
   private Boolean fal;
   private String endOfRedoType;
   private Boolean backedByVss;
   private BigDecimal container;

   public BigDecimal getRecord() {
      return this.record;
   }

   public void setRecord(BigDecimal record) {
      this.record = record;
   }

   public BigDecimal getStamp() {
      return this.stamp;
   }

   public void setStamp(BigDecimal stamp) {
      this.stamp = stamp;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public BigDecimal getDestination() {
      return this.destination;
   }

   public void setDestination(BigDecimal destination) {
      this.destination = destination;
   }

   public BigDecimal getThread() {
      return this.thread;
   }

   public void setThread(BigDecimal thread) {
      this.thread = thread;
   }

   public BigDecimal getSequence() {
      return this.sequence;
   }

   public void setSequence(BigDecimal sequence) {
      this.sequence = sequence;
   }

   public BigDecimal getResetlogChange() {
      return this.resetlogChange;
   }

   public void setResetlogChange(BigDecimal resetlogChange) {
      this.resetlogChange = resetlogChange;
   }

   public LocalDateTime getResetlogTime() {
      return this.resetlogTime;
   }

   public void setResetlogTime(LocalDateTime resetlogTime) {
      this.resetlogTime = resetlogTime;
   }

   public BigDecimal getResetlogId() {
      return this.resetlogId;
   }

   public void setResetlogId(BigDecimal resetlogId) {
      this.resetlogId = resetlogId;
   }

   public BigDecimal getFirstChange() {
      return this.firstChange;
   }

   public void setFirstChange(BigDecimal firstChange) {
      this.firstChange = firstChange;
   }

   public LocalDateTime getFirstTime() {
      return this.firstTime;
   }

   public void setFirstTime(LocalDateTime firstTime) {
      this.firstTime = firstTime;
   }

   public BigDecimal getNextChange() {
      return this.nextChange;
   }

   public void setNextChange(BigDecimal nextChange) {
      this.nextChange = nextChange;
   }

   public LocalDateTime getNextTime() {
      return this.nextTime;
   }

   public void setNextTime(LocalDateTime nextTime) {
      this.nextTime = nextTime;
   }

   public BigDecimal getBlocks() {
      return this.blocks;
   }

   public void setBlocks(BigDecimal blocks) {
      this.blocks = blocks;
   }

   public BigDecimal getBlockSize() {
      return this.blockSize;
   }

   public void setBlockSize(BigDecimal blockSize) {
      this.blockSize = blockSize;
   }

   public String getCreator() {
      return this.creator;
   }

   public void setCreator(String creator) {
      this.creator = creator;
   }

   public String getRegistrar() {
      return this.registrar;
   }

   public void setRegistrar(String registrar) {
      this.registrar = registrar;
   }

   public Boolean getStandbyDestination() {
      return this.standbyDestination;
   }

   public void setStandbyDestination(Boolean standbyDestination) {
      this.standbyDestination = standbyDestination;
   }

   public Boolean getArchived() {
      return this.archived;
   }

   public void setArchived(Boolean archived) {
      this.archived = archived;
   }

   public String getApplied() {
      return this.applied;
   }

   public void setApplied(String applied) {
      this.applied = applied;
   }

   public Boolean getDeleted() {
      return this.deleted;
   }

   public void setDeleted(Boolean deleted) {
      this.deleted = deleted;
   }

   public String getStatus() {
      return this.status;
   }

   public void setStatus(String status) {
      this.status = status;
   }

   public LocalDateTime getCompletionTime() {
      return this.completionTime;
   }

   public void setCompletionTime(LocalDateTime completionTime) {
      this.completionTime = completionTime;
   }

   public Boolean getDictionaryBegin() {
      return this.dictionaryBegin;
   }

   public void setDictionaryBegin(Boolean dictionaryBegin) {
      this.dictionaryBegin = dictionaryBegin;
   }

   public Boolean getDictionaryEnd() {
      return this.dictionaryEnd;
   }

   public void setDictionaryEnd(Boolean dictionaryEnd) {
      this.dictionaryEnd = dictionaryEnd;
   }

   public Boolean getEndOfRedo() {
      return this.endOfRedo;
   }

   public void setEndOfRedo(Boolean endOfRedo) {
      this.endOfRedo = endOfRedo;
   }

   public BigDecimal getBackupCount() {
      return this.backupCount;
   }

   public void setBackupCount(BigDecimal backupCount) {
      this.backupCount = backupCount;
   }

   public BigDecimal getArchivalThread() {
      return this.archivalThread;
   }

   public void setArchivalThread(BigDecimal archivalThread) {
      this.archivalThread = archivalThread;
   }

   public BigDecimal getActivation() {
      return this.activation;
   }

   public void setActivation(BigDecimal activation) {
      this.activation = activation;
   }

   public Boolean getRecoveryDestinationFile() {
      return this.recoveryDestinationFile;
   }

   public void setRecoveryDestinationFile(Boolean recoveryDestinationFile) {
      this.recoveryDestinationFile = recoveryDestinationFile;
   }

   public Boolean getCompressed() {
      return this.compressed;
   }

   public void setCompressed(Boolean compressed) {
      this.compressed = compressed;
   }

   public Boolean getFal() {
      return this.fal;
   }

   public void setFal(Boolean fal) {
      this.fal = fal;
   }

   public String getEndOfRedoType() {
      return this.endOfRedoType;
   }

   public void setEndOfRedoType(String endOfRedoType) {
      this.endOfRedoType = endOfRedoType;
   }

   public Boolean getBackedByVss() {
      return this.backedByVss;
   }

   public void setBackedByVss(Boolean backedByVss) {
      this.backedByVss = backedByVss;
   }

   public BigDecimal getContainer() {
      return this.container;
   }

   public void setContainer(BigDecimal container) {
      this.container = container;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("record", this.record).append("stamp", this.stamp).append("name", this.name).append("destination", this.destination).append("thread", this.thread).append("sequence", this.sequence).append("resetlogChange", this.resetlogChange).append("resetlogTime", this.resetlogTime).append("resetlogId", this.resetlogId).append("firstChange", this.firstChange).append("firstTime", this.firstTime).append("nextChange", this.nextChange).append("nextTime", this.nextTime).append("blocks", this.blocks).append("blockSize", this.blockSize).append("creator", this.creator).append("registrar", this.registrar).append("standbyDestination", this.standbyDestination).append("archived", this.archived).append("applied", this.applied).append("deleted", this.deleted).append("status", this.status).append("completionTime", this.completionTime).append("dictionaryBegin", this.dictionaryBegin).append("dictionaryEnd", this.dictionaryEnd).append("endOfRedo", this.endOfRedo).append("backupCount", this.backupCount).append("archivalThread", this.archivalThread).append("activation", this.activation).append("recoveryDestinationFile", this.recoveryDestinationFile).append("compressed", this.compressed).append("fal", this.fal).append("endOfRedoType", this.endOfRedoType).append("backedByVss", this.backedByVss).append("container", this.container).toString();
   }
}
