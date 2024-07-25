package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OnlineRedoLog {
   private BigDecimal group;
   private BigDecimal thread;
   private BigDecimal sequence;
   private BigDecimal bytes;
   private BigDecimal blockSize;
   private BigDecimal members;
   private Boolean archived;
   private String status;
   private BigDecimal firstChange;
   private LocalDateTime firstTime;
   private BigDecimal nextChange;
   private LocalDateTime nextTime;
   private BigDecimal container;

   public BigDecimal getGroup() {
      return this.group;
   }

   public void setGroup(BigDecimal group) {
      this.group = group;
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

   public BigDecimal getBytes() {
      return this.bytes;
   }

   public void setBytes(BigDecimal bytes) {
      this.bytes = bytes;
   }

   public BigDecimal getBlockSize() {
      return this.blockSize;
   }

   public void setBlockSize(BigDecimal blockSize) {
      this.blockSize = blockSize;
   }

   public BigDecimal getMembers() {
      return this.members;
   }

   public void setMembers(BigDecimal members) {
      this.members = members;
   }

   public Boolean getArchived() {
      return this.archived;
   }

   public void setArchived(Boolean archived) {
      this.archived = archived;
   }

   public String getStatus() {
      return this.status;
   }

   public void setStatus(String status) {
      this.status = status;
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

   public BigDecimal getContainer() {
      return this.container;
   }

   public void setContainer(BigDecimal container) {
      this.container = container;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("group", this.group).append("thread", this.thread).append("sequence", this.sequence).append("bytes", this.bytes).append("blockSize", this.blockSize).append("members", this.members).append("archived", this.archived).append("status", this.status).append("firstChange", this.firstChange).append("firstTime", this.firstTime).append("nextChange", this.nextChange).append("nextTime", this.nextTime).append("container", this.container).toString();
   }
}
