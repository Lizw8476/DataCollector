package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer;

import java.util.Map;

public class WriterMessageBean extends WriterMessage {
   private Map data;

   public Map getData() {
      return this.data;
   }

   public WriterMessageBean setData(Map data) {
      this.data = data;
      return this;
   }
}
