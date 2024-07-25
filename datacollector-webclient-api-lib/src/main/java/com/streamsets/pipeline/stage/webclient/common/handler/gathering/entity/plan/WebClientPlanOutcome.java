package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan;

import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;

public class WebClientPlanOutcome {
   private boolean more = true;
   private WebClientData data;
   private WebClientHeaders headers;

   public boolean hasMore() {
      return this.more;
   }

   public void setMore(boolean more) {
      this.more = more;
   }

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
