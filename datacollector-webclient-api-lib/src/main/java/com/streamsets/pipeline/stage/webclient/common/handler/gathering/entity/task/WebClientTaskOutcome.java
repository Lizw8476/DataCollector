package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task;

import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientReaction;

public interface WebClientTaskOutcome extends AutoCloseable {
   WebClientReaction getReaction();

   WebClientData getData();

   WebClientHeaders getHeaders();

   boolean hasMore();

   void setMore(boolean var1);
}
