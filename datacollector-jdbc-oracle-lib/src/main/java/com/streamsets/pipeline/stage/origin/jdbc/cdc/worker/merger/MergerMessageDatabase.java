package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger;

import java.util.Map;

public class MergerMessageDatabase extends MergerMessage {
   private Map data;

   public Map getData() {
      return this.data;
   }

   public MergerMessageDatabase setData(Map data) {
      this.data = data;
      return this;
   }
}
