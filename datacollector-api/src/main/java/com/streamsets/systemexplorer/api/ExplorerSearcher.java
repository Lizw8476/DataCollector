package com.streamsets.systemexplorer.api;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ExplorerSearcher {
   default List init(ExplorerRequestContext explorerRequestContext) {
      return Collections.emptyList();
   }

   Tree search(ExplorerLoaderContext var1, SearchRequest var2) throws InterruptedException;

   default void destroy() {
   }

   public static final class NoOp implements ExplorerSearcher {
      public static final NoOp NOOP = new NoOp();

      private NoOp() {
      }

      public Tree search(ExplorerLoaderContext explorerLoaderContext, SearchRequest searchRequest) {
         return ExplorerSearcher.Tree.root();
      }
   }

   public interface SearchRequest {
      String getSchemaElement();

      Map getFixedSchemaElements();

      String getSearch();

      int getExtraDepth();

      boolean isUpTruncate();

      int getOffset();

      int getLen();

      boolean isBoundSearch();
   }

   public static class Tree {
      private final Map attributes;
      private final String type;
      private Map children;

      public static Tree root() {
         return new Tree();
      }

      private Tree() {
         this.attributes = null;
         this.type = null;
      }

      public Tree(String name, String type) {
         this(Collections.singletonMap("name", name), type);
      }

      public Tree(Map attributes, String type) {
         this.type = (String)Utils.checkNotNull(type, "type");
         Utils.checkNotNull(attributes, "attributes");
         Utils.checkArgument(attributes.get("name") != null, "At least the name attribute is required");
         this.attributes = Collections.unmodifiableMap(new HashMap(attributes));
      }

      public Map getAttributes() {
         return this.attributes;
      }

      public String getName() {
         return (String)Optional.ofNullable(this.attributes).map((a) -> {
            return (String)a.get("name");
         }).orElse(null);
      }

      public String getType() {
         return this.type;
      }

      public Tree addChild(Tree tree) {
         if (this.children == null) {
            this.children = new LinkedHashMap();
         }

         this.children.put(tree.getName(), tree);
         return this;
      }

      public Tree getChild(String value) {
         return this.children == null ? null : (Tree)this.children.get(value);
      }

      public Collection getChildren() {
         return this.children == null ? null : this.children.values();
      }

      public String toString() {
         return "Tree{name='" + this.getName() + '\'' + ", type='" + this.type + '\'' + ", children=" + this.children + '}';
      }
   }
}
