package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerLog {
   private BigDecimal logId;
   private String fileName;
   private LocalDateTime lowTime;
   private LocalDateTime highTime;
   private BigDecimal databaseId;
   private String databaseName;
   private BigDecimal resetChange;
   private LocalDateTime resetChangeTime;
   private String compatible;
   private BigDecimal threadId;
   private BigDecimal threadSequence;
   private BigDecimal lowChange;
   private BigDecimal nextChange;
   private Boolean dictionaryBegin;
   private Boolean dictionaryEnd;
   private String type;
   private BigDecimal blockSize;
   private BigDecimal fileSize;
   private String info;
   private BigDecimal status;
   private BigDecimal container;

   public BigDecimal getLogId() {
      return this.logId;
   }

   public void setLogId(BigDecimal logId) {
      this.logId = logId;
   }

   public String getFileName() {
      return this.fileName;
   }

   public void setFileName(String fileName) {
      this.fileName = fileName;
   }

   public LocalDateTime getLowTime() {
      return this.lowTime;
   }

   public void setLowTime(LocalDateTime lowTime) {
      this.lowTime = lowTime;
   }

   public LocalDateTime getHighTime() {
      return this.highTime;
   }

   public void setHighTime(LocalDateTime highTime) {
      this.highTime = highTime;
   }

   public BigDecimal getDatabaseId() {
      return this.databaseId;
   }

   public void setDatabaseId(BigDecimal databaseId) {
      this.databaseId = databaseId;
   }

   public String getDatabaseName() {
      return this.databaseName;
   }

   public void setDatabaseName(String databaseName) {
      this.databaseName = databaseName;
   }

   public BigDecimal getResetChange() {
      return this.resetChange;
   }

   public void setResetChange(BigDecimal resetChange) {
      this.resetChange = resetChange;
   }

   public LocalDateTime getResetChangeTime() {
      return this.resetChangeTime;
   }

   public void setResetChangeTime(LocalDateTime resetChangeTime) {
      this.resetChangeTime = resetChangeTime;
   }

   public String getCompatible() {
      return this.compatible;
   }

   public void setCompatible(String compatible) {
      this.compatible = compatible;
   }

   public BigDecimal getThreadId() {
      return this.threadId;
   }

   public void setThreadId(BigDecimal threadId) {
      this.threadId = threadId;
   }

   public BigDecimal getThreadSequence() {
      return this.threadSequence;
   }

   public void setThreadSequence(BigDecimal threadSequence) {
      this.threadSequence = threadSequence;
   }

   public BigDecimal getLowChange() {
      return this.lowChange;
   }

   public void setLowChange(BigDecimal lowChange) {
      this.lowChange = lowChange;
   }

   public BigDecimal getNextChange() {
      return this.nextChange;
   }

   public void setNextChange(BigDecimal nextChange) {
      this.nextChange = nextChange;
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

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public BigDecimal getBlockSize() {
      return this.blockSize;
   }

   public void setBlockSize(BigDecimal blockSize) {
      this.blockSize = blockSize;
   }

   public BigDecimal getFileSize() {
      return this.fileSize;
   }

   public void setFileSize(BigDecimal fileSize) {
      this.fileSize = fileSize;
   }

   public String getInfo() {
      return this.info;
   }

   public void setInfo(String info) {
      this.info = info;
   }

   public BigDecimal getStatus() {
      return this.status;
   }

   public void setStatus(BigDecimal status) {
      this.status = status;
   }

   public BigDecimal getContainer() {
      return this.container;
   }

   public void setContainer(BigDecimal container) {
      this.container = container;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("logId", this.logId).append("fileName", this.fileName).append("lowTime", this.lowTime).append("highTime", this.highTime).append("databaseId", this.databaseId).append("databaseName", this.databaseName).append("resetChange", this.resetChange).append("resetChangeTime", this.resetChangeTime).append("compatible", this.compatible).append("threadId", this.threadId).append("threadSequence", this.threadSequence).append("lowChange", this.lowChange).append("nextChange", this.nextChange).append("dictionaryBegin", this.dictionaryBegin).append("dictionaryEnd", this.dictionaryEnd).append("type", this.type).append("blockSize", this.blockSize).append("fileSize", this.fileSize).append("info", this.info).append("status", this.status).append("container", this.container).toString();
   }
}
