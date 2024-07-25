package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger;

import java.util.Map;

public class MergerMessageBean extends MergerMessage {
   private Map data;

   public Map getData() {
      return this.data;
   }

   public MergerMessageBean setData(Map data) {
      this.data = data;
      return this;
   }
}
