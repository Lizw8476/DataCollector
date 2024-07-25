package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest;

import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;

public class WebClientQuestOutcome {
   private WebClientData data;
   private WebClientHeaders headers;

   public WebClientData getData() {
      return this.data;
   }

   public WebClientHeaders getHeaders() {
      return this.headers;
   }

   public void setData(WebClientData data) {
      this.data = data;
   }

   public void setHeaders(WebClientHeaders headers) {
      this.headers = headers;
   }
}
