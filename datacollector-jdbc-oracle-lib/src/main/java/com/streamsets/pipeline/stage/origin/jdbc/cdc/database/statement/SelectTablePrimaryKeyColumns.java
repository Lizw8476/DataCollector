package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TablePrimaryKeyColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.jdbi.v3.core.result.StreamConsumer;
import org.jdbi.v3.core.statement.Query;

public class SelectTablePrimaryKeyColumns extends StatementExecutor {
   private final TableObject table;

   public SelectTablePrimaryKeyColumns(OracleCDCOriginRealm realm, SessionScope scope, TableObject table) {
      super(realm, scope, UNLIMITED);
      this.table = table;
   }

   public StatementResult query(Consumer delegate) throws Exception {
      return (StatementResult)this.getRepository().getInterpreter().withHandle((handle) -> {
         StatementResult result = new StatementResult();
         ResultConsumer consumer = new ResultConsumer(result, delegate);
         Query query = handle.createQuery(OracleCDCOriginStatement.SelectTablePrimaryKeyColumns.statement());
         ((Query)((Query)((Query)((Query)query.setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(this.getFetchSize()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).bind(OracleCDCOriginStatement.SelectTablePrimaryKeyColumnsParameters.owner.name(), this.table.getSchema())).bind(OracleCDCOriginStatement.SelectTablePrimaryKeyColumnsParameters.table.name(), this.table.getName())).mapToBean(TablePrimaryKeyColumn.class).useStream(consumer);
         result.setHandle(handle);
         result.setQuery(query);
         return result;
      });
   }

   public TableObject getTable() {
      return this.table;
   }

   private class ResultConsumer implements StreamConsumer {
      private final ResultStreamConsumer consumer;

      protected ResultConsumer(StatementResult result, Consumer delegate) {
         this.consumer = new ResultStreamConsumer(result, delegate);
      }

      public void useStream(Stream stream) {
         stream.limit(SelectTablePrimaryKeyColumns.this.getLimit()).forEach(this.consumer);
      }
   }

   private static class ResultStreamConsumer implements Consumer {
      private final Consumer delegate;
      private final StatementResult result;

      protected ResultStreamConsumer(StatementResult result, Consumer delegate) {
         this.result = result;
         this.delegate = delegate;
      }

      public void accept(TablePrimaryKeyColumn bean) {
         this.delegate.accept(bean);
         this.result.getRecords().incrementAndGet();
      }
   }
}
