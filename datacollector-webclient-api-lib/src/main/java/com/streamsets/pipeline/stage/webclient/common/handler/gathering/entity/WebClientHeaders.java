package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity;

import java.util.Map;

public class WebClientHeaders {
   private final Map map;

   public WebClientHeaders(Map map) {
      this.map = map;
   }

   public Map getMap() {
      return this.map;
   }
}
