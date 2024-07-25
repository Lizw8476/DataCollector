package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.impl.Utils;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import org.parboiled.common.Preconditions;

public class RedoLog {
   private final ZoneId zoneId;
   private final String path;
   private final BigDecimal group;
   private final BigDecimal thread;
   private final BigDecimal sequence;
   private final LocalDateTime firstTime;
   private final LocalDateTime nextTime;
   private final BigDecimal firstChange;
   private final BigDecimal nextChange;
   private final boolean dictionaryBegin;
   private final boolean dictionaryEnd;
   private final String status;
   private final boolean onlineLog;
   private final boolean archived;

   public RedoLog(ZoneId zoneId, String path, BigDecimal group, BigDecimal thread, BigDecimal sequence, LocalDateTime firstTime, LocalDateTime nextTime, BigDecimal firstChange, BigDecimal nextChange, boolean dictionaryBegin, boolean dictionaryEnd, String status, boolean onlineLog, boolean archived) {
      this.zoneId = zoneId;
      this.path = (String)Preconditions.checkNotNull(path);
      this.group = group;
      this.thread = (BigDecimal)Preconditions.checkNotNull(thread);
      this.sequence = (BigDecimal)Preconditions.checkNotNull(sequence);
      this.firstTime = (LocalDateTime)Preconditions.checkNotNull(firstTime);
      this.nextTime = (LocalDateTime)Preconditions.checkNotNull(nextTime);
      this.firstChange = (BigDecimal)Preconditions.checkNotNull(firstChange);
      this.nextChange = (BigDecimal)Preconditions.checkNotNull(nextChange);
      this.dictionaryBegin = dictionaryBegin;
      this.dictionaryEnd = dictionaryEnd;
      this.status = ((String)Preconditions.checkNotNull(status)).toUpperCase();
      this.onlineLog = onlineLog;
      this.archived = archived;
   }

   public RedoLog(RedoLog redoLog) {
      this(redoLog.getZoneId(), redoLog.getPath(), redoLog.getGroup(), redoLog.getThread(), redoLog.getSequence(), redoLog.getFirstTime(), redoLog.getNextTime(), redoLog.getFirstChange(), redoLog.getNextChange(), redoLog.isDictionaryBegin(), redoLog.isDictionaryEnd(), redoLog.getStatus(), redoLog.isOnlineLog(), redoLog.isArchived());
   }

   public boolean hasSameData(RedoLog log) {
      return this.thread.equals(log.getThread()) && this.sequence.equals(log.getSequence());
   }

   public String toString() {
      String dict;
      if (this.dictionaryBegin && this.dictionaryEnd) {
         dict = "complete";
      } else if (this.dictionaryBegin) {
         dict = "begin";
      } else if (this.dictionaryEnd) {
         dict = "end";
      } else {
         dict = "no";
      }

      return Utils.format("{}, seq: {}/{}/{}, start: {} ({}), end: {} ({}), status: {}, online: {}, archived: {}, dictionary: {}", new Object[]{this.path, this.thread, this.group, this.sequence, this.firstChange, this.firstTime, this.nextChange, this.nextTime, this.status, this.onlineLog, this.archived, dict});
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         RedoLog log = (RedoLog)o;
         return this.dictionaryBegin == log.dictionaryBegin && this.dictionaryEnd == log.dictionaryEnd && this.onlineLog == log.onlineLog && this.archived == log.archived && this.path.equals(log.path) && Objects.equals(this.group, log.group) && this.thread.equals(log.thread) && this.sequence.equals(log.sequence) && this.firstTime.equals(log.firstTime) && Objects.equals(this.nextTime, log.nextTime) && this.firstChange.equals(log.firstChange) && this.nextChange.equals(log.nextChange) && this.status.equals(log.status);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.path, this.group, this.thread, this.sequence, this.firstTime, this.nextTime, this.firstChange, this.nextChange, this.dictionaryBegin, this.dictionaryEnd, this.status, this.onlineLog, this.archived});
   }

   public ZoneId getZoneId() {
      return this.zoneId;
   }

   public String getPath() {
      return this.path;
   }

   public BigDecimal getGroup() {
      return this.group;
   }

   public BigDecimal getThread() {
      return this.thread;
   }

   public BigDecimal getSequence() {
      return this.sequence;
   }

   public LocalDateTime getFirstTime() {
      return this.firstTime;
   }

   public LocalDateTime getNextTime() {
      return this.nextTime;
   }

   public BigDecimal getFirstChange() {
      return this.firstChange;
   }

   public BigDecimal getNextChange() {
      return this.nextChange;
   }

   public boolean isDictionaryBegin() {
      return this.dictionaryBegin;
   }

   public boolean isDictionaryEnd() {
      return this.dictionaryEnd;
   }

   public String getStatus() {
      return this.status;
   }

   public boolean isOnlineLog() {
      return this.onlineLog;
   }

   public boolean isArchived() {
      return this.archived;
   }

   public boolean timeWithin(LocalDateTime time) {
      return (this.getFirstTime().isBefore(time) || this.getFirstTime().isEqual(time)) && (this.getNextTime().isAfter(time) || this.getNextTime().isEqual(time));
   }

   public boolean timeBefore(LocalDateTime time) {
      return (this.getFirstTime().isAfter(time) || this.getFirstTime().isEqual(time)) && (this.getNextTime().isAfter(time) || this.getNextTime().isEqual(time));
   }

   public boolean timeAfter(LocalDateTime time) {
      return (this.getFirstTime().isBefore(time) || this.getFirstTime().isEqual(time)) && (this.getNextTime().isBefore(time) || this.getNextTime().isEqual(time));
   }
}
