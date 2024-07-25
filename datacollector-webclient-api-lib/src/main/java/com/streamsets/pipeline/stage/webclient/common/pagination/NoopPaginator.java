package com.streamsets.pipeline.stage.webclient.common.pagination;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;

public class NoopPaginator extends Paginator {
   public NoopPaginator(WebClientRealm realm) {
      super(realm);
   }

   public void paginateLinkInHeaders(WebClientHeaders headers) {
   }

   public void paginateLinkInBody(Record record) {
   }

   public void paginatePage(long delta) {
   }

   public void paginateOffset(long delta) {
   }
}
