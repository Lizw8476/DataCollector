package com.streamsets.datacollector.runner.explorer;

import com.streamsets.datacollector.validation.Issues;
import com.streamsets.systemexplorer.api.ExplorerSearcher;

public interface Searcher {
   Response getCurrent();

   Response search(ExplorerSearcher.SearchRequest var1, long var2);

   Response cancel();

   public static class Response {
      private final String id;
      private final Status status;
      private final Issues issues;
      private final ExplorerSearcher.Tree data;

      public Response(String id, Status status, Issues issues, ExplorerSearcher.Tree data) {
         this.id = id;
         this.status = status;
         this.issues = issues;
         this.data = data;
      }

      public String getId() {
         return this.id;
      }

      public Status getStatus() {
         return this.status;
      }

      public Issues getIssues() {
         return this.issues;
      }

      public ExplorerSearcher.Tree getData() {
         return this.data;
      }

      public String toString() {
         return "Response{id='" + this.id + '\'' + ", status=" + this.status + '}';
      }
   }

   public static enum Status {
      NO_SEARCH,
      PREPARE_SEARCH,
      SEARCHING,
      SEARCH_CANCELED,
      SEARCH_ERROR,
      SEARCH_TIMEOUT,
      FINISHED;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{NO_SEARCH, PREPARE_SEARCH, SEARCHING, SEARCH_CANCELED, SEARCH_ERROR, SEARCH_TIMEOUT, FINISHED};
      }
   }
}
