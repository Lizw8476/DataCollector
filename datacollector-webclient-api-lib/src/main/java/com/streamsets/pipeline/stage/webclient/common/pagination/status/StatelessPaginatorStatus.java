package com.streamsets.pipeline.stage.webclient.common.pagination.status;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class StatelessPaginatorStatus extends PaginatorStatus {
   public StatelessPaginatorStatus(WebClientRealm realm) {
      super(realm);
   }

   public void flush() {
   }
}
