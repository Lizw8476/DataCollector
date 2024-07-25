package com.streamsets.datacollector.runner.explorer;

import com.streamsets.systemexplorer.api.ExplorerSearcher;

public class AsyncSearcher implements Searcher {
   private final AsyncCommandExecutor asyncCommandExecutor;
   private final SyncSearcher delegate;
   private AsyncCommandExecutor.CommandFuture future;

   public AsyncSearcher(AsyncCommandExecutor asyncCommandExecutor, SyncSearcher delegate) {
      this.asyncCommandExecutor = asyncCommandExecutor;
      this.delegate = delegate;
   }

   public Searcher.Response getCurrent() {
      return this.delegate.getCurrent();
   }

   public synchronized Searcher.Response search(final ExplorerSearcher.SearchRequest searchRequest, final long timeoutMillis) {
      Searcher.Response response = this.delegate.prepareSearch();
      this.future = this.asyncCommandExecutor.submit(new AsyncCommandExecutor.Command() {
         public Object call() {
            return AsyncSearcher.this.delegate.search(searchRequest, timeoutMillis);
         }

         public void onTimeOut() {
            AsyncSearcher.this.delegate.timeout();
         }
      }, timeoutMillis);
      return response;
   }

   public synchronized Searcher.Response cancel() {
      if (this.delegate.getCurrent().getStatus() == Searcher.Status.SEARCHING) {
         this.asyncCommandExecutor.cancel(this.future.getCommandId());
         this.delegate.cancel();
      }

      return this.delegate.getCurrent();
   }
}
