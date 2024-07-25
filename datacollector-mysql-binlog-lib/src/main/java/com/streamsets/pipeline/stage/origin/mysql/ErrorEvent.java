package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.BinaryLogClient;

public class ErrorEvent {
   private long eventInstant;
   private ErrorEventType errorEvent;
   private Exception exception;
   private long serverId = -1L;
   private String binlogFilename = null;
   private long binlogPosition = -1L;

   public ErrorEvent(long eventInstant, ErrorEventType errorEvent, Exception exception, BinaryLogClient client) {
      this.eventInstant = eventInstant;
      this.errorEvent = errorEvent;
      this.exception = exception;
      this.serverId = client != null ? client.getMasterServerId() : -1L;
      this.binlogFilename = client != null ? client.getBinlogFilename() : null;
      this.binlogPosition = client != null ? client.getBinlogPosition() : -1L;
   }

   public long getEventInstant() {
      return this.eventInstant;
   }

   public ErrorEventType getErrorEvent() {
      return this.errorEvent;
   }

   public Exception getException() {
      return this.exception;
   }

   public long getServerId() {
      return this.serverId;
   }

   public String getBinlogFilename() {
      return this.binlogFilename;
   }

   public long getBinlogPosition() {
      return this.binlogPosition;
   }
}
