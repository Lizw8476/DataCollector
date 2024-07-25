package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.util.DirectedGraph;
import com.streamsets.pipeline.lib.jdbc.multithread.util.TopologicalSorter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ExecutionException;

public final class ReferentialTblOrderProvider extends TableOrderProvider.BaseTableOrderProvider {
   private static final int MAX_REFERRED_TABLE_CACHE_SIZE = 1000;
   private final Connection connection;
   private final DirectedGraph directedGraph;
   private final LoadingCache referredTables;
   private volatile boolean areAllEdgesConstructed;
   private Queue orderedTables;
   private final JdbcUtil jdbcUtil = UtilsProvider.getJdbcUtil();

   public ReferentialTblOrderProvider(Connection conn) {
      this.connection = conn;
      this.directedGraph = new DirectedGraph();
      this.referredTables = CacheBuilder.newBuilder().maximumSize(1000L).build(new CacheLoader<String, Set<String>>() {
         public Set load(String key) throws SQLException {
            TableContext tableContext = ReferentialTblOrderProvider.this.getTableContext(key);
            return ReferentialTblOrderProvider.this.jdbcUtil.getReferredTables(ReferentialTblOrderProvider.this.connection, tableContext.getSchema(), tableContext.getTableName());
         }
      });
      this.areAllEdgesConstructed = false;
      this.orderedTables = new LinkedList();
   }

   public void addTable(String qualifiedTableName) {
      this.directedGraph.addVertex(qualifiedTableName);
      this.areAllEdgesConstructed = false;
   }

   public Queue calculateOrder() throws SQLException, ExecutionException, StageException {
      if (!this.areAllEdgesConstructed) {
         this.orderedTables = new LinkedList();
         Iterator topologicalOrderIterator = this.directedGraph.vertices().iterator();

         while(topologicalOrderIterator.hasNext()) {
            String qualifiedTableName = (String)topologicalOrderIterator.next();
            Set referredTableSetForThisContext = (Set)this.referredTables.get(qualifiedTableName);
            TableContext tableContext = this.getTableContext(qualifiedTableName);
            Iterator var5 = referredTableSetForThisContext.iterator();

            while(var5.hasNext()) {
               String referredTable = (String)var5.next();
               TableContext referredTableContext = this.getTableContext(tableContext.getSchema(), referredTable);
               if (referredTableContext != null && !referredTableContext.getQualifiedName().equals(tableContext.getQualifiedName())) {
                  this.directedGraph.addDirectedEdge(referredTableContext.getQualifiedName(), qualifiedTableName);
               }
            }
         }

         this.areAllEdgesConstructed = true;

         try {
            topologicalOrderIterator = (new TopologicalSorter<>(this.directedGraph, String::compareTo)).sort().iterator();
            topologicalOrderIterator.forEachRemaining((table) -> {
               this.orderedTables.add(table);
            });
         } catch (IllegalStateException var8) {
            throw new StageException(JdbcErrors.JDBC_68, new Object[]{var8.getMessage()});
         }
      }

      return new LinkedList(this.orderedTables);
   }
}
