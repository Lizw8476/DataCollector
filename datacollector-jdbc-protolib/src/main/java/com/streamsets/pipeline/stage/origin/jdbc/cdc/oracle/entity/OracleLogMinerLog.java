package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public class OracleLogMinerLog {
   private BigDecimal logId;
   private String fileName;
   private LocalDateTime lowTime;
   private LocalDateTime highTime;
   private BigDecimal dbId;
   private String dbName;
   private BigDecimal resetScn;
   private LocalDateTime resetScnTime;
   private String compatible;
   private BigDecimal threadId;
   private BigDecimal threadSqn;
   private BigDecimal lowScn;
   private BigDecimal nextScn;
   private Boolean dictionaryBegin;
   private Boolean dictionaryEnd;
   private String type;
   private BigDecimal blocksize;
   private BigDecimal filesize;
   private String info;
   private BigDecimal status;
   private BigDecimal conId;

   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else if (that != null && this.getClass() == that.getClass()) {
         OracleLogMinerLog oracleInstance = (OracleLogMinerLog)that;
         return Objects.equals(this.getFileName(), oracleInstance.getFileName());
      } else {
         return false;
      }
   }

   public int hashCode() {
      return super.hashCode();
   }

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

   public BigDecimal getDbId() {
      return this.dbId;
   }

   public void setDbId(BigDecimal dbId) {
      this.dbId = dbId;
   }

   public String getDbName() {
      return this.dbName;
   }

   public void setDbName(String dbName) {
      this.dbName = dbName;
   }

   public BigDecimal getResetScn() {
      return this.resetScn;
   }

   public void setResetScn(BigDecimal resetScn) {
      this.resetScn = resetScn;
   }

   public LocalDateTime getResetScnTime() {
      return this.resetScnTime;
   }

   public void setResetScnTime(LocalDateTime resetScnTime) {
      this.resetScnTime = resetScnTime;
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

   public BigDecimal getThreadSqn() {
      return this.threadSqn;
   }

   public void setThreadSqn(BigDecimal threadSqn) {
      this.threadSqn = threadSqn;
   }

   public BigDecimal getLowScn() {
      return this.lowScn;
   }

   public void setLowScn(BigDecimal lowScn) {
      this.lowScn = lowScn;
   }

   public BigDecimal getNextScn() {
      return this.nextScn;
   }

   public void setNextScn(BigDecimal nextScn) {
      this.nextScn = nextScn;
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

   public BigDecimal getBlocksize() {
      return this.blocksize;
   }

   public void setBlocksize(BigDecimal blocksize) {
      this.blocksize = blocksize;
   }

   public BigDecimal getFilesize() {
      return this.filesize;
   }

   public void setFilesize(BigDecimal filesize) {
      this.filesize = filesize;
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

   public BigDecimal getConId() {
      return this.conId;
   }

   public void setConId(BigDecimal conId) {
      this.conId = conId;
   }
}
