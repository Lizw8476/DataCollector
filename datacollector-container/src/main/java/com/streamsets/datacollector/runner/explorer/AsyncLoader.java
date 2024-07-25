package com.streamsets.datacollector.runner.explorer;

import java.util.function.Function;

public class AsyncLoader implements Loader {
   private final AsyncCommandExecutor asyncCommandExecutor;
   private final SyncLoader delegate;
   private AsyncCommandExecutor.CommandFuture future;

   public AsyncLoader(AsyncCommandExecutor asyncCommandExecutor, SyncLoader delegate) {
      this.asyncCommandExecutor = asyncCommandExecutor;
      this.delegate = delegate;
   }

   public Loader.Response getCurrent() {
      return this.delegate.getCurrent();
   }

   public synchronized Loader.Response load(final long timeoutMillis) {
      Loader.Response response = this.delegate.prepareLoad();
      this.future = this.asyncCommandExecutor.submit(new AsyncCommandExecutor.Command() {
         public Object call() {
            return AsyncLoader.this.delegate.load(timeoutMillis);
         }

         public void onTimeOut() {
            AsyncLoader.this.delegate.timeout();
         }
      }, timeoutMillis);
      return response;
   }

   public synchronized Loader.Response cancel() {
      if (this.delegate.getCurrent().getStatus() == Loader.Status.LOADING) {
         this.asyncCommandExecutor.cancel(this.future.getCommandId());
         this.delegate.cancel();
      }

      return this.delegate.getCurrent();
   }

   public Object use(Function dataUser) {
      return this.delegate.use(dataUser);
   }

   public void discard() {
      this.delegate.discard();
   }
}
