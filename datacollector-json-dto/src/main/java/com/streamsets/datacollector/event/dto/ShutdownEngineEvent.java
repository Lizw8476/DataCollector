package com.streamsets.datacollector.event.dto;

public class ShutdownEngineEvent implements Event {
   private String info;

   public String getInfo() {
      return this.info;
   }

   public ShutdownEngineEvent setInfo(String info) {
      this.info = info;
      return this;
   }
}
