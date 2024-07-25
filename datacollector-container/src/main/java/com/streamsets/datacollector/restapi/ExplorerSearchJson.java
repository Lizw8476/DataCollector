package com.streamsets.datacollector.restapi;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.streamsets.datacollector.restapi.bean.IssuesJson;
import com.streamsets.datacollector.runner.explorer.Searcher;
import com.streamsets.systemexplorer.api.ExplorerSearcher;
import java.util.Collection;
import java.util.stream.Collectors;

public class ExplorerSearchJson {
   private final Searcher.Response searchResponse;

   public ExplorerSearchJson(Searcher.Response searchResponse) {
      this.searchResponse = searchResponse;
   }

   public String getId() {
      return this.searchResponse.getId();
   }

   public Searcher.Status getStatus() {
      return this.searchResponse.getStatus();
   }

   public IssuesJson getIssues() {
      return this.searchResponse.getIssues() == null ? null : new IssuesJson(this.searchResponse.getIssues());
   }

   @JsonInclude(Include.NON_NULL)
   public TreeJson getData() {
      return this.searchResponse.getData() == null ? null : new TreeJson(this.searchResponse.getData());
   }

   public static class TreeJson {
      private final ExplorerSearcher.Tree tree;

      public TreeJson(ExplorerSearcher.Tree tree) {
         this.tree = tree;
      }

      public String getName() {
         return this.tree.getName();
      }

      public String getType() {
         return this.tree.getType();
      }

      @JsonInclude(Include.NON_NULL)
      public Collection getChildren() {
         return this.tree.getChildren() == null ? null : (Collection)this.tree.getChildren().stream().map(TreeJson::new).collect(Collectors.toList());
      }
   }
}
