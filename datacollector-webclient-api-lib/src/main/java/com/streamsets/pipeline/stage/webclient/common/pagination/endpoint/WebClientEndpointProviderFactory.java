package com.streamsets.pipeline.stage.webclient.common.pagination.endpoint;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;

public class WebClientEndpointProviderFactory {
   private WebClientEndpointProviderFactory() {
   }

   public static WebClientEndpointProvider build(WebClientRealm realm) {
      return (WebClientEndpointProvider)(realm.getConfiguration().response().paginationMode().equals(PaginationModeValues.None) ? new WebClientSingleEndpointProvider(realm.getConfiguration().connection().requestEndpoint()) : new WebClientQueuedEndpointProvider(new String[]{realm.getConfiguration().connection().requestEndpoint()}));
   }
}
