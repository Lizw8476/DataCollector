package com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.EventType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.NoticeType;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public abstract class OracleCDCOriginMessage {
   private long signal;
   private EventType type;
   private EventRecord event;
   private NoticeType notice;
   private LocalDateTime ingested;
   private final LocalDateTime produced;

   public OracleCDCOriginMessage() {
      this.type = EventType.RECORD;
      this.produced = LocalDateTime.now();
   }

   public long getSignal() {
      return this.signal;
   }

   public OracleCDCOriginMessage setSignal(long signal) {
      this.signal = signal;
      return this;
   }

   public EventType getType() {
      return this.type;
   }

   public OracleCDCOriginMessage setType(EventType type) {
      this.type = type;
      return this;
   }

   public EventRecord getEvent() {
      return this.event;
   }

   public void setEvent(EventRecord event) {
      this.event = event;
   }

   public NoticeType getNotice() {
      return this.notice;
   }

   public OracleCDCOriginMessage setNotice(NoticeType notice) {
      this.notice = notice;
      return this;
   }

   public LocalDateTime getIngested() {
      return this.ingested;
   }

   public void setIngested(LocalDateTime ingested) {
      this.ingested = ingested;
   }

   public LocalDateTime getProduced() {
      return this.produced;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("signal", this.signal).append("type", this.type).append("event", this.event).append("notice", this.notice).append("ingested", this.ingested).append("produced", this.produced).toString();
   }
}
