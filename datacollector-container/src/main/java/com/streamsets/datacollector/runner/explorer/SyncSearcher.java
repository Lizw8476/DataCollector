package com.streamsets.datacollector.runner.explorer;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.systemexplorer.api.ExplorerLoaderContext;
import com.streamsets.systemexplorer.api.ExplorerRequestContext;
import com.streamsets.systemexplorer.api.ExplorerSearcher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class SyncSearcher implements Searcher {
   private final String id;
   private final Explorer.Context context;
   private final Loader dataLoader;
   private final Runnable cleanUp;
   @VisibleForTesting
   volatile Searcher.Response response;
   @VisibleForTesting
   volatile Thread searchThread;
   private static final Set NO_CLEAN_UP_STATUS;
   private static final Set SEARCH_IN_PROGRESS_STATUS;

   public SyncSearcher(String id, Explorer.Context context, Loader dataLoader, Runnable cleanUp) {
      this.id = id;
      this.context = context;
      this.dataLoader = dataLoader;
      this.cleanUp = cleanUp;
      this.response = new Searcher.Response(id, Searcher.Status.NO_SEARCH, new Issues(), (ExplorerSearcher.Tree)null);
   }

   public synchronized Searcher.Response getCurrent() {
      Searcher.Response var1;
      try {
         var1 = this.response;
      } finally {
         if (!NO_CLEAN_UP_STATUS.contains(this.response.getStatus())) {
            this.response = new Searcher.Response(this.id, Searcher.Status.NO_SEARCH, new Issues(), (ExplorerSearcher.Tree)null);
            this.cleanUp.run();
         }

      }

      return var1;
   }

   public synchronized Searcher.Response prepareSearch() {
      if (SEARCH_IN_PROGRESS_STATUS.contains(this.response.getStatus())) {
         throw new IllegalStateException(String.format("Searcher '%s', search already started", this.id));
      } else {
         this.response = new Searcher.Response(this.id, Searcher.Status.PREPARE_SEARCH, new Issues(), (ExplorerSearcher.Tree)null);
         return this.response;
      }
   }

   Searcher.Response executeSearch(ExplorerSearcher.SearchRequest searchRequest) throws InterruptedException {
      IssueCreator issueCreator = this.context.getIssueCreator();
      List issues = new ArrayList();
      ExplorerSearcher searcher = this.context.getSearcher();
      ClassLoader loaderClassLoader = searcher.getClass().getClassLoader();

      try {
         issues.addAll((Collection)LambdaUtil.withClassLoader(loaderClassLoader, () -> {
            return searcher.init((ExplorerRequestContext)this.context);
         }));
      } catch (Exception var11) {
         if (var11 instanceof InterruptedException) {
            throw var11;
         }

         issues.add(issueCreator.create(ExplorerErrorCode.EXPLORER_03, var11.getMessage()));
      }

      Searcher.Status status;
      ExplorerSearcher.Tree searchResult;
      if (issues.isEmpty()) {
         try {
            searchResult = (ExplorerSearcher.Tree)LambdaUtil.withClassLoader(loaderClassLoader, () -> {
               return (ExplorerSearcher.Tree)this.dataLoader.use((data) -> {
                  try {
                     return searcher.search((ExplorerLoaderContext)this.context, searchRequest);
                  } catch (InterruptedException var5) {
                     throw new RuntimeException(var5);
                  }
               });
            });
            status = Searcher.Status.FINISHED;
         } catch (Exception var10) {
            if (var10 instanceof InterruptedException) {
               throw var10;
            }

            status = Searcher.Status.SEARCH_ERROR;
            searchResult = null;
            issues.add(issueCreator.create(ExplorerErrorCode.EXPLORER_08, var10.getMessage()));
         }
      } else {
         status = Searcher.Status.SEARCH_ERROR;
         searchResult = null;
      }

      try {
         LambdaUtil.withClassLoader(loaderClassLoader, () -> {
            searcher.destroy();
            return null;
         });
      } catch (Exception var9) {
         if (var9 instanceof InterruptedException) {
            throw var9;
         }

         issues.add(issueCreator.create(ExplorerErrorCode.EXPLORER_05, var9.getMessage()));
      }

      return this.response.getStatus() == Searcher.Status.SEARCHING ? new Searcher.Response(this.id, status, new Issues(issues), searchResult) : this.response;
   }

   public Searcher.Response search(ExplorerSearcher.SearchRequest searchRequest, long timeoutMillis) {
      try {
         synchronized(this) {
            if (this.response.getStatus() != Searcher.Status.PREPARE_SEARCH) {
               throw new IllegalStateException("prepareSearch() must be call before search()");
            }

            this.response = new Searcher.Response(this.id, Searcher.Status.SEARCHING, new Issues(), (ExplorerSearcher.Tree)null);
         }

         try {
            this.searchThread = Thread.currentThread();
            this.response = this.executeSearch(searchRequest);
         } finally {
            this.searchThread = null;
         }
      } catch (InterruptedException var12) {
      }

      return this.response;
   }

   synchronized Searcher.Response abort(Searcher.Status endStatus) {
      if (this.searchThread != null) {
         this.searchThread.interrupt();
         this.searchThread = null;
      }

      this.response = new Searcher.Response(this.id, endStatus, new Issues(), (ExplorerSearcher.Tree)null);
      return this.response;
   }

   public Searcher.Response cancel() {
      return this.abort(Searcher.Status.SEARCH_CANCELED);
   }

   public Searcher.Response timeout() {
      return this.abort(Searcher.Status.SEARCH_TIMEOUT);
   }

   static {
      NO_CLEAN_UP_STATUS = EnumSet.of(Searcher.Status.NO_SEARCH, Searcher.Status.PREPARE_SEARCH, Searcher.Status.SEARCHING);
      SEARCH_IN_PROGRESS_STATUS = EnumSet.of(Searcher.Status.PREPARE_SEARCH, Searcher.Status.SEARCHING);
   }
}
