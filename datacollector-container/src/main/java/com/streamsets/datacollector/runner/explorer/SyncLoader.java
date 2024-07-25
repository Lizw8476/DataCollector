package com.streamsets.datacollector.runner.explorer;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.runner.explorer.tabular.ExplorerSchemaSql;
import com.streamsets.datacollector.runner.explorer.tabular.TabularToJdbcExplorerDataConverter;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.systemexplorer.api.ExplorerData;
import com.streamsets.systemexplorer.api.ExplorerDataBoundaries;
import com.streamsets.systemexplorer.api.ExplorerLoader;
import com.streamsets.systemexplorer.api.ExplorerRequestContext;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public class SyncLoader implements Loader {
   private final Explorer.Context context;
   private final TabularToJdbcExplorerDataConverter dataConverter;
   private volatile DelayedDiscardExplorerData data;
   @VisibleForTesting
   volatile Loader.Response response;
   @VisibleForTesting
   volatile Thread loadThread;
   private static final Set LOAD_IN_PROGRESS_STATUS;

   public SyncLoader(Explorer.Context context) {
      this.context = context;
      this.dataConverter = context.getLoader() instanceof ExplorerLoader.NoOp ? new TabularToJdbcExplorerDataConverter(new ExplorerSchemaSql(context.getSchema())) : null;
      this.createNewResponse(Loader.Status.NOT_LOADED, new Issues(), this.getEmptyData());
   }

   public Loader.Response getCurrent() {
      return this.response;
   }

   ExplorerData getEmptyData() {
      ExplorerLoader loader = this.context.getLoader();
      ClassLoader loaderClassLoader = loader.getClass().getClassLoader();
      ExplorerData emptyData = (ExplorerData)LambdaUtil.withClassLoader(loaderClassLoader, () -> {
         return loader.getEmptyData();
      });
      return this.dataConverter == null ? emptyData : this.dataConverter.convert(emptyData);
   }

   Loader.Response executeLoad() throws InterruptedException {
      IssueCreator issueCreator = this.context.getIssueCreator();
      List issues = new ArrayList();
      ExplorerLoader loader = this.context.getLoader();
      ClassLoader loaderClassLoader = loader.getClass().getClassLoader();

      Loader.Status status;
      ExplorerData newData;
      try {
         issues.addAll((Collection)LambdaUtil.withClassLoader(loaderClassLoader, () -> {
            return loader.init((ExplorerRequestContext)this.context);
         }));
      } catch (Exception var10) {
         if (var10 instanceof InterruptedException) {
            throw var10;
         }

         status = Loader.Status.LOAD_ERROR;
         newData = null;
         issues.add(issueCreator.create(ExplorerErrorCode.EXPLORER_00, var10.getMessage()));
      }

      if (issues.isEmpty()) {
         try {
            newData = (ExplorerData)LambdaUtil.withClassLoader(loaderClassLoader, () -> {
               ExplorerData explorerData = loader.getEmptyData();
               loader.load(explorerData, null);
               return explorerData;
            });
            newData = this.dataConverter == null ? newData : this.dataConverter.convert(newData);
            status = Loader.Status.LOADED;
         } catch (Exception var9) {
            if (var9 instanceof InterruptedException) {
               throw var9;
            }

            status = Loader.Status.LOAD_ERROR;
            newData = null;
            issues.add(issueCreator.create(ExplorerErrorCode.EXPLORER_01, var9.getMessage()));
         }
      } else {
         status = Loader.Status.LOAD_ERROR;
         newData = null;
      }

      try {
         LambdaUtil.withClassLoader(loaderClassLoader, () -> {
            loader.destroy();
            return null;
         });
      } catch (Exception var8) {
         if (var8 instanceof InterruptedException) {
            throw var8;
         }

         issues.add(issueCreator.create(ExplorerErrorCode.EXPLORER_02, var8.getMessage()));
      }

      if (this.response.getStatus() == Loader.Status.LOADING) {
         this.createNewResponse(status, new Issues(issues), newData);
      }

      return this.response;
   }

   public Loader.Response prepareLoad() {
      if (LOAD_IN_PROGRESS_STATUS.contains(this.response.getStatus())) {
         throw new IllegalStateException("Load already started");
      } else {
         this.createNewResponse(Loader.Status.PREPARE_LOAD, new Issues(), this.data);
         return this.response;
      }
   }

   public Loader.Response load(long timeoutMillis) {
      try {
         synchronized(this) {
            if (this.response.getStatus() != Loader.Status.PREPARE_LOAD) {
               throw new IllegalStateException("prepareLoad() must be call before load()");
            }

            this.createNewResponse(Loader.Status.LOADING, new Issues(), this.data);
            this.loadThread = Thread.currentThread();
         }

         this.response = this.executeLoad();
      } catch (InterruptedException var6) {
      }

      return this.response;
   }

   synchronized Loader.Response abort(Loader.Status endStatus) {
      if (this.loadThread != null) {
         this.loadThread.interrupt();
         this.loadThread = null;
      }

      this.createNewResponse(endStatus, new Issues(), this.data);
      return this.response;
   }

   public Loader.Response cancel() {
      return this.abort(Loader.Status.LOAD_CANCELED);
   }

   public Loader.Response timeout() {
      return this.abort(Loader.Status.LOAD_TIMEOUT);
   }

   synchronized void createNewResponse(Loader.Status status, Issues issues, ExplorerData data) {
      if (this.data != null) {
         this.data.discard();
      }

      this.data = new DelayedDiscardExplorerData(data);
      this.response = new Loader.Response(status, issues);
   }

   public Object use(Function dataUser) {
      return this.data.useData(dataUser);
   }

   public void discard() {
      this.data.discard();
   }

   static {
      LOAD_IN_PROGRESS_STATUS = EnumSet.of(Loader.Status.PREPARE_LOAD, Loader.Status.LOADING);
   }

   @VisibleForTesting
   static class DelayedDiscardExplorerData extends ExplorerData {
      private final ExplorerData delegate;
      private volatile boolean discard;
      private volatile int useCounter;

      public DelayedDiscardExplorerData(ExplorerData delegate) {
         super(null);
         this.delegate = delegate;
      }

      public Object getData() {
         return this.delegate.getData();
      }

      public void discard() {
         this.discard = true;
         if (this.useCounter == 0) {
            synchronized(this) {
               if (this.useCounter == 0) {
                  this.discardNow();
               }
            }
         }

      }

      boolean isDiscard() {
         return this.discard;
      }

      void discardNow() {
         if (this.delegate != null) {
            this.delegate.discard();
         }

         this.useCounter = -1;
      }

      public synchronized Object useData(Function dataUser) {
         if (this.useCounter == -1) {
            throw new IllegalStateException("TODO data discarded");
         } else {
            synchronized(this) {
               if (this.useCounter == -1) {
                  throw new IllegalStateException("TODO data discarded");
               }

               ++this.useCounter;
            }

            boolean var12 = false;

            Object var2;
            try {
               var12 = true;
               var2 = dataUser.apply(this);
               var12 = false;
            } finally {
               if (var12) {
                  synchronized(this) {
                     --this.useCounter;
                     if (this.useCounter == 0 && this.isDiscard()) {
                        this.discardNow();
                     }

                  }
               }
            }

            synchronized(this) {
               --this.useCounter;
               if (this.useCounter == 0 && this.isDiscard()) {
                  this.discardNow();
               }

               return var2;
            }
         }
      }
   }
}
