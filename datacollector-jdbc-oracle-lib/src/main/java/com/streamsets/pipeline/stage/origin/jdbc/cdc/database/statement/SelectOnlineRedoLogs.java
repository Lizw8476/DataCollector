package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.OnlineLog;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import java.math.BigDecimal;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.jdbi.v3.core.result.StreamConsumer;
import org.jdbi.v3.core.statement.Query;

public class SelectOnlineRedoLogs extends StatementExecutor {
   private final BigDecimal startChange;
   private final BigDecimal stopChange;

   public SelectOnlineRedoLogs(OracleCDCOriginRealm realm, SessionScope scope, BigDecimal startChange, BigDecimal stopChange) {
      super(realm, scope, UNLIMITED);
      this.startChange = startChange;
      this.stopChange = stopChange;
   }

   public StatementResult query(Consumer delegate) throws Exception {
      return (StatementResult)this.getRepository().getInterpreter().withHandle((handle) -> {
         StatementResult result = new StatementResult();
         ResultConsumer consumer = new ResultConsumer(result, delegate);
         Query query = handle.createQuery(OracleCDCOriginStatement.SelectOnlineRedoLogs.statement());
         ((Query)((Query)((Query)((Query)query.setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(this.getFetchSize()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).bind(OracleCDCOriginStatement.SelectOnlineRedoLogsParameters.start.name(), this.startChange.toPlainString())).bind(OracleCDCOriginStatement.SelectOnlineRedoLogsParameters.stop.name(), this.stopChange.toPlainString())).mapToBean(OnlineLog.class).useStream(consumer);
         result.setHandle(handle);
         result.setQuery(query);
         return result;
      });
   }

   private class ResultConsumer implements StreamConsumer {
      private final ResultStreamConsumer consumer;

      protected ResultConsumer(StatementResult result, Consumer delegate) {
         this.consumer = new ResultStreamConsumer(result, delegate);
      }

      public void useStream(Stream stream) throws Exception {
         stream.limit(SelectOnlineRedoLogs.this.getLimit()).forEach(this.consumer);
      }
   }

   private static class ResultStreamConsumer implements Consumer {
      private final Consumer delegate;
      private final StatementResult result;

      protected ResultStreamConsumer(StatementResult result, Consumer delegate) {
         this.result = result;
         this.delegate = delegate;
      }

      public void accept(OnlineLog bean) {
         this.delegate.accept(bean);
         this.result.getRecords().incrementAndGet();
      }
   }
}
