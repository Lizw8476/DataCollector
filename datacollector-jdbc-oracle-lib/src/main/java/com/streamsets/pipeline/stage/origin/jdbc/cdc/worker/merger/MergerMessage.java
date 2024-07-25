package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginMessage;

public abstract class MergerMessage extends OracleCDCOriginMessage {
   public String toString() {
      return super.toString();
   }
}
