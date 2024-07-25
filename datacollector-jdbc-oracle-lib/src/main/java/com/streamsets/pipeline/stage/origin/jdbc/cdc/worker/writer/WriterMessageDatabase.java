package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer;

import java.util.Map;

public class WriterMessageDatabase extends WriterMessage {
   private Map data;

   public Map getData() {
      return this.data;
   }

   public WriterMessageDatabase setData(Map data) {
      this.data = data;
      return this;
   }
}
