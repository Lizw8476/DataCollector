package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task;

import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.OkHttpData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.OkHttpHeaders;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.OkHttpReaction;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OkHttpTaskOutcome implements WebClientTaskOutcome {
   private static final Logger logger = LoggerFactory.getLogger(OkHttpTaskOutcome.class);
   private final OkHttpReaction reaction;
   private final OkHttpData data;
   private final OkHttpHeaders headers;
   private boolean hasMore;

   public OkHttpTaskOutcome(OkHttpReaction reaction, OkHttpData data, OkHttpHeaders headers) {
      this.reaction = reaction;
      this.data = data;
      this.headers = headers;
   }

   public WebClientReaction getReaction() {
      return this.reaction;
   }

   public WebClientData getData() {
      return this.data;
   }

   public WebClientHeaders getHeaders() {
      return this.headers;
   }

   public boolean hasMore() {
      return this.hasMore;
   }

   public void setMore(boolean hasMore) {
      this.hasMore = hasMore;
   }

   public void close() throws Exception {
      try {
         if (this.data != null) {
            this.data.close();
         }
      } catch (Throwable var2) {
         logger.trace("Unexpected error closing data", var2);
      }

   }
}
