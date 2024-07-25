package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginMessage;

public abstract class WriterMessage extends OracleCDCOriginMessage {
   public String toString() {
      return super.toString();
   }
}
