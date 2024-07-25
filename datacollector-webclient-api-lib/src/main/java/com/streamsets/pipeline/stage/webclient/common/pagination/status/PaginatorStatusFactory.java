package com.streamsets.pipeline.stage.webclient.common.pagination.status;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;

public class PaginatorStatusFactory {
   private PaginatorStatusFactory() {
   }

   public static PaginatorStatus build(WebClientRealm realm) {
      return (PaginatorStatus)(!realm.getConfiguration().response().paginationMode().equals(PaginationModeValues.None) && realm.getSource().equals(WebClientStageSource.Processor) ? new StatefulPaginatorStatus(realm) : new StatelessPaginatorStatus(realm));
   }
}
