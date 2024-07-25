package com.streamsets.datacollector.event.json;

public class RestartEngineEventJson implements EventJson {
   private String info;

   public String getInfo() {
      return this.info;
   }

   public RestartEngineEventJson setInfo(String info) {
      this.info = info;
      return this;
   }
}
