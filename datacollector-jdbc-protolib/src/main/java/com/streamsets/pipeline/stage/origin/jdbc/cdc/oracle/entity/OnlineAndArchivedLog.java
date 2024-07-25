package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public class OnlineAndArchivedLog {
   private String type;
   private String archive;
   private Integer thread;
   private Integer sequence;
   private BigDecimal scnFirst;
   private BigDecimal scnNext;
   private LocalDateTime timeFirst;
   private LocalDateTime timeNext;
   private Boolean dictionaryBegin;
   private Boolean dictionaryEnd;
   private BigDecimal stamp;

   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else if (that != null && this.getClass() == that.getClass()) {
         OnlineAndArchivedLog onlineAndArchivedLog = (OnlineAndArchivedLog)that;
         return Objects.equals(this.getArchive(), onlineAndArchivedLog.getArchive());
      } else {
         return false;
      }
   }

   public int hashCode() {
      return super.hashCode();
   }

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public String getArchive() {
      return this.archive;
   }

   public void setArchive(String archive) {
      this.archive = archive;
   }

   public Integer getThread() {
      return this.thread;
   }

   public void setThread(Integer thread) {
      this.thread = thread;
   }

   public Integer getSequence() {
      return this.sequence;
   }

   public void setSequence(Integer sequence) {
      this.sequence = sequence;
   }

   public BigDecimal getScnFirst() {
      return this.scnFirst;
   }

   public void setScnFirst(BigDecimal scnFirst) {
      this.scnFirst = scnFirst;
   }

   public BigDecimal getScnNext() {
      return this.scnNext;
   }

   public void setScnNext(BigDecimal scnNext) {
      this.scnNext = scnNext;
   }

   public LocalDateTime getTimeFirst() {
      return this.timeFirst;
   }

   public void setTimeFirst(LocalDateTime timeFirst) {
      this.timeFirst = timeFirst;
   }

   public LocalDateTime getTimeNext() {
      return this.timeNext;
   }

   public void setTime_next(LocalDateTime timeNext) {
      this.timeNext = timeNext;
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

   public BigDecimal getStamp() {
      return this.stamp;
   }

   public void setStamp(BigDecimal stamp) {
      this.stamp = stamp;
   }
}
