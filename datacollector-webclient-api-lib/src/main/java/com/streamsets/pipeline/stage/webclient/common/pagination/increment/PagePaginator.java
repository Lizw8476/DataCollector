package com.streamsets.pipeline.stage.webclient.common.pagination.increment;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class PagePaginator extends IncrementalPaginator {
   public PagePaginator(WebClientRealm realm) {
      super(realm);
   }

   protected long getStartAt() {
      long offsetValue = this.offset.getValue();
      return offsetValue <= 0L ? offsetValue : this.getRealm().getConfiguration().response().startAtPage();
   }

   protected long getStopAt() {
      return this.getRealm().getConfiguration().response().stopAtPage();
   }

   public void paginatePage(long delta) {
      this.paginateIncrement(delta);
   }

   public void paginateOffset(long delta) {
   }
}
