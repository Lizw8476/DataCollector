package com.streamsets.pipeline.stage.origin.mysql.metrics;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.mysql.ErrorEventType;
import com.streamsets.pipeline.stage.origin.mysql.Errors;

public class MySQLBinLogSourceErrorCounters {
   private long connectionEvents = 0L;
   private long connectionErrors = 0L;
   private long binlogErrors = 0L;

   public void update(ErrorEventType errorEventType, long count) {
      switch (errorEventType) {
         case CONNECT:
         case DISCONNECT:
            this.connectionEvents += count;
            break;
         case CONNECTION_FAILURE:
            this.connectionErrors += count;
            break;
         case COMMUNICATION_FAILURE:
         case EVENT_DESERIALIZATION_FAILURE:
            this.binlogErrors += count;
            break;
         default:
            throw new StageException(Errors.MYSQL_015, new Object[]{errorEventType.name()});
      }

   }

   public long getConnectionEvents() {
      return this.connectionEvents;
   }

   public void setConnectionEvents(long connectionEvents) {
      this.connectionEvents = connectionEvents;
   }

   public long getConnectionErrors() {
      return this.connectionErrors;
   }

   public void setConnectionErrors(long connectionErrors) {
      this.connectionErrors = connectionErrors;
   }

   public long getBinlogErrors() {
      return this.binlogErrors;
   }

   public void setBinlogErrors(long binlogErrors) {
      this.binlogErrors = binlogErrors;
   }
}
