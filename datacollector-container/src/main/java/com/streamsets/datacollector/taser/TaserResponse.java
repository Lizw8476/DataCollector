package com.streamsets.datacollector.taser;

public class TaserResponse {
   private int status;
   private Object data;

   public int getStatus() {
      return this.status;
   }

   public TaserResponse setStatus(int status) {
      this.status = status;
      return this;
   }

   public Object getData() {
      return this.data;
   }

   public TaserResponse setData(Object data) {
      this.data = data;
      return this;
   }
}
