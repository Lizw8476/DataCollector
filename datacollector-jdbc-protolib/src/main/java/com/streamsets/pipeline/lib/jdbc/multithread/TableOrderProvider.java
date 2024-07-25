package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.StageException;
import java.sql.SQLException;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public interface TableOrderProvider {
   void initialize(Map<String, TableContext> var1) throws SQLException, ExecutionException, StageException;

   Queue getOrderedTables() throws SQLException, ExecutionException, StageException;

   public abstract static class BaseTableOrderProvider implements TableOrderProvider {
      private static final Logger LOG = LoggerFactory.getLogger(TableOrderProvider.class);
      private static final Joiner NEW_LINE_JOINER = Joiner.on("\n");
      private Map<String, TableContext> tableContextMap;
      private Queue tableQueue;

      public void initialize(Map<String, TableContext> allTableContexts) throws SQLException, ExecutionException, StageException {
         this.tableContextMap = allTableContexts;
         allTableContexts.keySet().forEach(this::addTable);
         this.tableQueue = this.calculateOrder();
         LOG.info("Ordering of Tables : \n {}", NEW_LINE_JOINER.join(this.tableQueue));
      }

      TableContext getTableContext(String schema, String tableName) {
         return (TableContext)this.tableContextMap.get(TableContextUtil.getQualifiedTableName(schema, tableName));
      }

      TableContext getTableContext(String qualifiedTableName) {
         return (TableContext)this.tableContextMap.get(qualifiedTableName);
      }

      public Queue getOrderedTables() throws SQLException, ExecutionException, StageException {
         return this.tableQueue;
      }

      abstract Queue calculateOrder() throws SQLException, ExecutionException, StageException;

      abstract void addTable(String var1);
   }
}
