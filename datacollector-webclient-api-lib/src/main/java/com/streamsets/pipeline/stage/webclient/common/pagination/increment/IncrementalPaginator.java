package com.streamsets.pipeline.stage.webclient.common.pagination.increment;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import com.streamsets.pipeline.stage.webclient.common.offset.version.v1.WebClientOffset;
import com.streamsets.pipeline.stage.webclient.common.pagination.Paginator;
import java.util.Optional;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public abstract class IncrementalPaginator extends Paginator {
   private final ELEval endpointEval;
   private final ELVars endpointVars;
   private final String endpoint;
   protected final long stopAt;
   protected final WebClientOffset offset;
   protected ReadWriteLock offsetLock;

   public IncrementalPaginator(WebClientRealm realm) {
      super(realm);
      Optional endpoint = this.getEndpointProvider().poll();
      if (endpoint.isEmpty()) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0048, new Object[0]);
      } else {
         this.endpoint = (String)endpoint.get();
         this.endpointEval = this.getRealm().getContext().createELEval("Endpoint Evaluator");
         this.endpointVars = this.getRealm().getContext().createELVars();
         this.offset = (WebClientOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity();
         this.offset.setValue(this.getStartAt());
         this.offsetLock = new ReentrantReadWriteLock();
         this.stopAt = this.getStopAt();
         this.addInitialEndpoints();
      }
   }

   public void paginateLinkInHeaders(WebClientHeaders headers) {
   }

   public void paginateLinkInBody(Record record) {
   }

   protected synchronized String currentEndpoint() {
      Lock lock = this.offsetLock.readLock();

      String current;
      try {
         lock.lock();
         this.endpointVars.addVariable("startAt", this.offset.getValue());
         current = (String)this.endpointEval.eval(this.endpointVars, this.endpoint, String.class);
      } finally {
         lock.unlock();
      }

      return current;
   }

   protected boolean hasLimit() {
      return this.stopAt >= 0L;
   }

   protected abstract long getStartAt();

   protected abstract long getStopAt();

   private void addInitialEndpoints() {
      int threads = this.getRealm().getConfiguration().request().requestThreads();
      this.enqueue(this.currentEndpoint());
      Lock lock = this.offsetLock.writeLock();

      try {
         lock.lock();
         if (threads > 1) {
            for(int i = 0; i <= threads; ++i) {
               if (this.hasLimit() && (long)i >= this.stopAt) {
                  this.stop();
                  break;
               }

               this.offset.incValue(1L);
               this.enqueue(this.currentEndpoint());
            }
         }
      } finally {
         lock.unlock();
      }

   }

   protected void paginateIncrement(long inc) {
      Lock lock = this.offsetLock.writeLock();

      try {
         lock.lock();
         this.offset.incValue(inc);
         if (this.hasLimit() && this.offset.getValue() >= this.stopAt) {
            this.stop();
         }
      } finally {
         lock.unlock();
      }

      this.enqueue(this.currentEndpoint());
   }
}
