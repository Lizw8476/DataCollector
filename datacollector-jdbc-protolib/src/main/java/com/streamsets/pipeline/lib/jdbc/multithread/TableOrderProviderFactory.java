package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;

public final class TableOrderProviderFactory {
   private final Connection connection;
   private final TableOrderStrategy tableOrderStrategy;

   public TableOrderProviderFactory(Connection connection, TableOrderStrategy tableOrderStrategy) {
      this.connection = connection;
      this.tableOrderStrategy = tableOrderStrategy;
   }

   public TableOrderProvider create() {
      switch (this.tableOrderStrategy) {
         case NONE:
            return new DefaultTableOrderProvider(new LinkedHashSet());
         case ALPHABETICAL:
            return new DefaultTableOrderProvider(new TreeSet());
         case REFERENTIAL_CONSTRAINTS:
            return new ReferentialTblOrderProvider(this.connection);
         default:
            throw new IllegalArgumentException(Utils.format("Unknown table order strategy: {}", new Object[]{this.tableOrderStrategy}));
      }
   }

   private static final class DefaultTableOrderProvider extends TableOrderProvider.BaseTableOrderProvider {
      final Set orderedTableContexts;

      DefaultTableOrderProvider(Set orderedTableContexts) {
         this.orderedTableContexts = orderedTableContexts;
      }

      public Queue calculateOrder() throws SQLException, ExecutionException, StageException {
         return new LinkedList(this.orderedTableContexts);
      }

      public void addTable(String qualifiedTableName) {
         this.orderedTableContexts.add(qualifiedTableName);
      }
   }
}
