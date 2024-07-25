package com.streamsets.pipeline.stage.webclient.common.pagination;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;

public class PaginatorProviderFactory {
   private PaginatorProviderFactory() {
   }

   public static PaginatorProvider build(WebClientRealm realm) {
      return (PaginatorProvider)(!realm.getConfiguration().response().paginationMode().equals(PaginationModeValues.None) && realm.getSource().equals(WebClientStageSource.Processor) ? new MultiPaginatorProvider(realm) : new SinglePaginatorProvider(PaginatorFactory.build(realm)));
   }
}
