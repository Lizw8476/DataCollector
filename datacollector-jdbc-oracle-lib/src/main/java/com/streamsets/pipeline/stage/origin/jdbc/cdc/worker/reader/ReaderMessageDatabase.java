package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader;

import java.util.Map;

public class ReaderMessageDatabase extends ReaderMessage {
   private Map data;

   public Map getData() {
      return this.data;
   }

   public ReaderMessageDatabase setData(Map data) {
      this.data = data;
      return this;
   }
}
