package com.streamsets.pipeline.stage.webclient.common.pagination;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import com.streamsets.pipeline.stage.webclient.common.pagination.endpoint.WebClientEndpointProvider;
import com.streamsets.pipeline.stage.webclient.common.pagination.endpoint.WebClientEndpointProviderFactory;
import com.streamsets.pipeline.stage.webclient.common.pagination.status.PaginatorStatus;
import com.streamsets.pipeline.stage.webclient.common.pagination.status.PaginatorStatusFactory;
import java.util.concurrent.atomic.AtomicBoolean;

public abstract class Paginator {
   protected final WebClientRealm realm;
   protected AtomicBoolean stopped;
   protected PaginatorStatus status;
   protected final WebClientEndpointProvider endpointProvider;

   public Paginator(WebClientRealm realm) {
      this.realm = realm;
      this.stopped = new AtomicBoolean(false);
      this.status = PaginatorStatusFactory.build(realm);
      this.endpointProvider = WebClientEndpointProviderFactory.build(realm);
   }

   public WebClientEndpointProvider getEndpointProvider() {
      return this.endpointProvider;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public PaginatorStatus getStatus() {
      return this.status;
   }

   public void setStatus(PaginatorStatus status) {
      this.status = status;
   }

   public void stop() {
      this.stopped.set(true);
   }

   public boolean isStopped() {
      return this.stopped.get();
   }

   public abstract void paginateLinkInHeaders(WebClientHeaders var1);

   public abstract void paginateLinkInBody(Record var1);

   public abstract void paginatePage(long var1);

   public abstract void paginateOffset(long var1);

   public void enqueue(String endpoint) {
      if (!this.isStopped()) {
         try {
            this.getEndpointProvider().add(endpoint);
         } catch (InterruptedException var3) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0050, new Object[]{endpoint, var3.toString()});
         }
      }

   }
}
