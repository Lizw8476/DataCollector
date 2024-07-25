package com.streamsets.datacollector.taser;

public class TaserRequest {
   private static final int VERSION = 2;
   private Object data;

   public Object getData() {
      return this.data;
   }

   public TaserRequest setData(Object data) {
      this.data = data;
      return this;
   }

   public int getVersion() {
      return 2;
   }
}
