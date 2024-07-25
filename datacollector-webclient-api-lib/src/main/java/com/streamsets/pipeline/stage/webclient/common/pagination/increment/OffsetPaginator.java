package com.streamsets.pipeline.stage.webclient.common.pagination.increment;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class OffsetPaginator extends IncrementalPaginator {
   public OffsetPaginator(WebClientRealm realm) {
      super(realm);
   }

   protected long getStartAt() {
      long offsetValue = this.offset.getValue();
      return offsetValue == 0L ? offsetValue : this.getRealm().getConfiguration().response().startAtOffset();
   }

   protected long getStopAt() {
      return this.getRealm().getConfiguration().response().stopAtOffset();
   }

   public void paginatePage(long delta) {
   }

   public void paginateOffset(long delta) {
      this.paginateIncrement(delta);
   }
}
