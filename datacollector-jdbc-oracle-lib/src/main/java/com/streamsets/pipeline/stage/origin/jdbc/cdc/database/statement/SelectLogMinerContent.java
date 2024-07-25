package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.handler.logminer.LogMinerHandlerConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementFetchResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.jdbi.v3.core.result.StreamConsumer;
import org.jdbi.v3.core.statement.Query;

public class SelectLogMinerContent extends StatementExecutor {
   private final Optional startChange;
   private final Optional stopChange;

   public SelectLogMinerContent(OracleCDCOriginRealm realm, SessionScope scope, Optional startChange, Optional stopChange) {
      super(realm, scope, UNLIMITED);
      this.startChange = startChange;
      this.stopChange = stopChange;
   }

   public StatementFetchResult fetch() throws Exception {
      return (StatementFetchResult)this.getRepository().getInterpreter().withHandle((handle) -> {
         if (this.getRealm().getDatabaseCatalog().getCondition().isEmpty()) {
            LogVault.warn("No table in filter criteria. Mining anyway for proper handling of dictionary changes");
            LogVault.warn("Reconfigure the stage if this is due to a misconfiguration");
         }

         Query query = handle.createQuery(this.getRealm().getDatabaseCatalog().getCondition().isEmpty() ? OracleCDCOriginStatement.SelectLogMinerContentNoTable.statement() : OracleCDCOriginStatement.SelectLogMinerContent.statement());
         return new StatementFetchResult(handle, query, ((Query)((Query)((Query)((Query)((Query)((Query)((Query)query.setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(this.getFetchSize()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).bind(OracleCDCOriginStatement.SelectLogMinerContentParameters.container.name(), this.getRealm().getDatabaseContainer().getContainerUniqueIdentifier())).bindList(OracleCDCOriginStatement.SelectLogMinerContentParameters.other_operations.name(), LogMinerHandlerConstants.SCANNED_OTHER_OPERATIONS)).bindList(OracleCDCOriginStatement.SelectLogMinerContentParameters.table_operations.name(), this.getRealm().getConfiguration().data.trackLobs() ? LogMinerHandlerConstants.SCANNED_TABLE_OPERATIONS_WITH_LOB : LogMinerHandlerConstants.SCANNED_TABLE_OPERATIONS_WITHOUT_LOB)).define(OracleCDCOriginStatement.SelectLogMinerContentParameters.clause.name(), this.getRealm().getDatabaseCatalog().getClause().get())).define(OracleCDCOriginStatement.SelectLogMinerContentParameters.criteria.name(), this.getRealm().getDatabaseCatalog().getCriteria().get())).mapToBean(LogMinerContent.class));
      });
   }

   public StatementResult query(Consumer delegate) throws Exception {
      return (StatementResult)this.getRepository().getInterpreter().withHandle((handle) -> {
         StatementResult result = new StatementResult();
         ResultConsumer consumer = new ResultConsumer(result, delegate);
         this.fetch().getResult().useStream(consumer);
         return result;
      });
   }

   private class ResultConsumer implements StreamConsumer {
      private final ResultStreamConsumer consumer;

      protected ResultConsumer(StatementResult result, Consumer delegate) {
         this.consumer = new ResultStreamConsumer(result, delegate);
      }

      public void useStream(Stream stream) throws Exception {
         stream.limit(SelectLogMinerContent.this.getLimit()).forEach(this.consumer);
      }
   }

   private static class ResultStreamConsumer implements Consumer {
      private final Consumer delegate;
      private final StatementResult result;

      protected ResultStreamConsumer(StatementResult result, Consumer delegate) {
         this.result = result;
         this.delegate = delegate;
      }

      public void accept(LogMinerContent bean) {
         this.delegate.accept(bean);
         this.result.getRecords().incrementAndGet();
      }
   }
}
