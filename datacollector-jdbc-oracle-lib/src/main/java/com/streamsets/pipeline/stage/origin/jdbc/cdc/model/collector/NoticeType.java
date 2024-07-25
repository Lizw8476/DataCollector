package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum NoticeType {
   BATCH_TIMEOUT,
   TRANSACTION_TIMEOUT;

   // $FF: synthetic method
   private static NoticeType[] $values() {
      return new NoticeType[]{BATCH_TIMEOUT, TRANSACTION_TIMEOUT};
   }
}
