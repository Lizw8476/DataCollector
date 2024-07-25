package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginMessage;

public abstract class ReaderMessage extends OracleCDCOriginMessage {
   public String toString() {
      return super.toString();
   }
}
