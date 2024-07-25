package com.streamsets.datacollector.event.dto;

public class RestartEngineEvent implements Event {
   private String info;

   public String getInfo() {
      return this.info;
   }

   public RestartEngineEvent setInfo(String info) {
      this.info = info;
      return this;
   }
}
