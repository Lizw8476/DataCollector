package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.RedoLog;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RedoLogBound {
   private RedoLog redolog;
   private LocalDateTime time;
   private BigDecimal scn;

   public RedoLog getRedolog() {
      return this.redolog;
   }

   public RedoLogBound setRedolog(RedoLog redolog) {
      this.redolog = redolog;
      return this;
   }

   public BigDecimal getScn() {
      return this.scn;
   }

   public LocalDateTime getTime() {
      return this.time;
   }

   public RedoLogBound setTime(LocalDateTime time) {
      this.time = time;
      return this;
   }

   public RedoLogBound setScn(BigDecimal scn) {
      this.scn = scn;
      return this;
   }

   public boolean isNull() {
      return this.getRedolog() == null;
   }

   public boolean redologStartsBefore(RedoLog redolog) {
      return redolog.getFirstTime().isBefore(this.getTime()) || redolog.getFirstTime().isEqual(this.getTime()) && redolog.getFirstChange().compareTo(this.getScn()) < 0;
   }

   public boolean redologStartsAfter(RedoLog redolog) {
      return redolog.getFirstTime().isAfter(this.getTime()) || redolog.getFirstTime().isEqual(this.getTime()) && redolog.getFirstChange().compareTo(this.getScn()) > 0;
   }

   public boolean redologEndsBefore(RedoLog redolog) {
      return redolog.getNextTime().isBefore(this.getTime()) || redolog.getNextTime().isEqual(this.getTime()) && redolog.getNextChange().compareTo(this.getScn()) < 0;
   }

   public boolean redologEndsAfter(RedoLog redolog) {
      return redolog.getNextTime().isAfter(this.getTime()) || redolog.getNextTime().isEqual(this.getTime()) && redolog.getNextChange().compareTo(this.getScn()) > 0;
   }
}
