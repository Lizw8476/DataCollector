package com.streamsets.datacollector.runner.explorer;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.systemexplorer.api.ExplorerSearcher;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AsyncExplorer implements Explorer {
   private final String id;
   private final Explorer.Context context;
   private final Loader loader;
   private final int maxConcurrentSearches;
   final Map searchers;
   private final AsyncCommandExecutor asyncCommandExecutor;

   public AsyncExplorer(String id, Explorer.Context context, AsyncCommandExecutor asyncCommandExecutor, int maxConcurrentSearches) {
      this.id = id;
      this.context = context;
      this.maxConcurrentSearches = maxConcurrentSearches;
      this.searchers = new ConcurrentHashMap();
      this.asyncCommandExecutor = asyncCommandExecutor;
      this.loader = new AsyncLoader(asyncCommandExecutor, new SyncLoader(context));
   }

   public String getId() {
      return this.id;
   }

   public String getPipelineId() {
      return this.context.getPipelineId();
   }

   public String getStageId() {
      return this.context.getStageId();
   }

   @VisibleForTesting
   Map getSearchers() {
      return this.searchers;
   }

   @VisibleForTesting
   Loader getLoader() {
      return this.loader;
   }

   public Loader.Response load(boolean reload, long timeoutMillis) {
      boolean doLoad;
      switch (this.getLoader().getCurrent().getStatus()) {
         case NOT_LOADED:
         case LOAD_CANCELED:
         case LOAD_ERROR:
         case LOAD_TIMEOUT:
            doLoad = true;
            break;
         case PREPARE_LOAD:
         case LOADING:
         case LOADED:
            doLoad = reload;
            break;
         default:
            throw new IllegalStateException("Unexpected Loader.Status: " + this.getLoader().getCurrent().getStatus());
      }

      return doLoad ? this.getLoader().load(timeoutMillis) : this.getLoader().getCurrent();
   }

   public Loader.Response getLoad() {
      return this.getLoader().getCurrent();
   }

   public Loader.Response cancelLoad() {
      return this.getLoader().cancel();
   }

   @VisibleForTesting
   Searcher.Response createMaxSearchesResponse() {
      Issues issues = new Issues();
      issues.add(this.context.getIssueCreator().create(ExplorerErrorCode.EXPLORER_09));
      return new Searcher.Response(null, Searcher.Status.SEARCH_ERROR, issues, (ExplorerSearcher.Tree)null);
   }

   public synchronized Searcher.Response search(ExplorerSearcher.SearchRequest searchRequest, long timeoutMillis) {
      if (this.getSearchers().size() >= this.maxConcurrentSearches) {
         return this.createMaxSearchesResponse();
      } else {
         String searchId = ExplorerUtils.createSearchId(this.id);
         Searcher searcher = this.createAsyncSearcher(searchId, this.asyncCommandExecutor);
         this.getSearchers().put(searchId, searcher);
         return searcher.search(searchRequest, timeoutMillis);
      }
   }

   @VisibleForTesting
   AsyncSearcher createAsyncSearcher(String searchId, AsyncCommandExecutor commandExecutor) {
      return new AsyncSearcher(commandExecutor, this.createSyncSearcher(searchId, this.context, this.getLoader(), () -> {
         this.getSearchers().remove(searchId);
      }));
   }

   @VisibleForTesting
   SyncSearcher createSyncSearcher(String id, Explorer.Context context, Loader dataLoader, Runnable cleanUp) {
      return new SyncSearcher(id, context, dataLoader, cleanUp);
   }

   @VisibleForTesting
   Searcher createNoSearchSearcher() {
      Issues issues = new Issues();
      issues.add(this.context.getIssueCreator().create(ExplorerErrorCode.EXPLORER_10));
      final Searcher.Response response = new Searcher.Response(null, Searcher.Status.NO_SEARCH, issues, (ExplorerSearcher.Tree)null);
      return new Searcher() {
         public Searcher.Response getCurrent() {
            return response;
         }

         public Searcher.Response search(ExplorerSearcher.SearchRequest searchRequest, long timeoutMillis) {
            throw new UnsupportedOperationException();
         }

         public Searcher.Response cancel() {
            return response;
         }
      };
   }

   public Searcher.Response getSearch(String searchId) {
      return ((Searcher)this.getSearchers().getOrDefault(searchId, this.createNoSearchSearcher())).getCurrent();
   }

   public Searcher.Response cancelSearch(String searchId) {
      return ((Searcher)this.getSearchers().getOrDefault(searchId, this.createNoSearchSearcher())).cancel();
   }

   public void discard() {
      this.getLoader().discard();
   }
}
