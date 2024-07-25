package com.streamsets.datacollector.event.json;

public class ShutdownEngineEventJson implements EventJson {
   private String info;

   public String getInfo() {
      return this.info;
   }

   public ShutdownEngineEventJson setInfo(String info) {
      this.info = info;
      return this;
   }
}
