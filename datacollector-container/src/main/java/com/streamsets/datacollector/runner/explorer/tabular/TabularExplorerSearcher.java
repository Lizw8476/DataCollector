package com.streamsets.datacollector.runner.explorer.tabular;

import com.google.common.base.Preconditions;
import com.streamsets.systemexplorer.api.ExplorerData;
import com.streamsets.systemexplorer.api.ExplorerLoaderContext;
import com.streamsets.systemexplorer.api.ExplorerRequestContext;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import com.streamsets.systemexplorer.api.ExplorerSearcher;
import com.streamsets.systemexplorer.api.ExplorerSearcher.Tree;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class TabularExplorerSearcher implements ExplorerSearcher {
   private final ExplorerSchema schema;
   private final TabularToJdbcExplorerDataConverter tabularToJdbcConverter;
   private final JooqTabularSearch jooqTabularSearch;

   public TabularExplorerSearcher(ExplorerSchema def) {
      Preconditions.checkNotNull(def, "def");
      this.schema = def;
      ExplorerSchemaSql explorerSchemaSql = new ExplorerSchemaSql(this.schema);
      this.tabularToJdbcConverter = new TabularToJdbcExplorerDataConverter(explorerSchemaSql);
      this.jooqTabularSearch = new JooqTabularSearch(new HashSet(explorerSchemaSql.getElements()), explorerSchemaSql.getTable(), new HashSet(explorerSchemaSql.getColumns()));
   }

   JooqTabularSearch getJooqTabularSearch() {
      return this.jooqTabularSearch;
   }

   public ExplorerData convertData(ExplorerData explorerData) {
      return this.tabularToJdbcConverter.convert(explorerData);
   }

   void tabularRowToTree(ExplorerSearcher.Tree tree, String[] row, int depth) {
      if (depth < row.length) {
         boolean stop = false;
         String value = row[depth];
         String type = row[depth + 1];
         ExplorerSearcher.Tree child = tree.getChild(value);
         if (child == null) {
            if (value != null) {
               child = new ExplorerSearcher.Tree(value, type);
               tree.addChild(child);
            } else {
               stop = true;
            }
         }

         if (!stop) {
            this.tabularRowToTree(child, row, depth + 2);
         }
      }

   }

   List upTruncate(ExplorerSearcher.Tree tree, int levels) {
      if (levels >= 0) {
         return tree.getChildren() != null ? (List)tree.getChildren().stream().flatMap((t) -> {
            return this.upTruncate(t, levels - 1).stream();
         }).collect(Collectors.toList()) : Collections.emptyList();
      } else {
         return Arrays.asList(tree);
      }
   }

   ExplorerSearcher.Tree tabularToTree(String elementName, boolean upTruncate, List<String[]> rows) {
      ExplorerSearcher.Tree tree = Tree.root();
      rows.forEach((row) -> {
         this.tabularRowToTree(tree, row, 0);
      });
      if (!upTruncate) {
         return tree;
      } else {
         ExplorerSearcher.Tree upTruncatedTree = Tree.root();
         int level = this.getSchemaElementChain(elementName).indexOf(elementName);
         Iterator var7 = this.upTruncate(tree, level).iterator();

         while(var7.hasNext()) {
            ExplorerSearcher.Tree truncated = (ExplorerSearcher.Tree)var7.next();
            upTruncatedTree.addChild(truncated);
         }

         return upTruncatedTree;
      }
   }

   List getSchemaElementChain(String schemaElement) {
      List chain = this.schema.getParents(schemaElement);
      if (chain == null) {
         throw new IllegalArgumentException(String.format("Invalid schema element '%s'", schemaElement));
      } else {
         chain = new ArrayList(chain);
         chain.add(schemaElement);
         return chain;
      }
   }

   Set getSchemaElementChildren(String schemaElement, int extraLevel) {
      return this.schema.getChildrenNames(schemaElement, extraLevel);
   }

   public ExplorerSearcher.Tree search(ExplorerLoaderContext explorerLoaderContext, ExplorerSearcher.SearchRequest search) throws InterruptedException {
      List schemaElements = new ArrayList();
      schemaElements.addAll(this.getSchemaElementChain(search.getSchemaElement()));
      schemaElements.addAll(this.getSchemaElementChildren(search.getSchemaElement(), search.getExtraDepth()));
      List res = this.getJooqTabularSearch().search((Connection)explorerLoaderContext.getData().getData(), schemaElements, search.getFixedSchemaElements(), search.getSearch(), search.getOffset(), search.getLen());
      return this.tabularToTree(search.getSchemaElement(), search.isUpTruncate(), res);
   }
}
