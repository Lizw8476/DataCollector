package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.description.OracleCDCOriginDatabaseFilterConfigurationBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.jdbi.v3.core.result.StreamConsumer;
import org.jdbi.v3.core.statement.Query;

public class SelectTablesFiltered extends StatementExecutor {
   private final OracleCDCOriginDatabaseFilterConfigurationBean filter;

   public SelectTablesFiltered(OracleCDCOriginRealm realm, SessionScope scope, OracleCDCOriginDatabaseFilterConfigurationBean filter) {
      super(realm, scope, UNLIMITED);
      this.filter = filter;
   }

   public StatementResult query(Consumer delegate) throws Exception {
      return (StatementResult)this.getRepository().getInterpreter().withHandle((handle) -> {
         StatementResult result = new StatementResult();
         ResultConsumer consumer = new ResultConsumer(result, delegate);
         Query query = handle.createQuery(OracleCDCOriginStatement.SelectTablesFiltered.statement());
         ((Query)((Query)((Query)((Query)((Query)((Query)((Query)query.setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(this.getFetchSize()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).bind(OracleCDCOriginStatement.SelectTablesFilteredParameters.owner_inclusion.name(), StringUtils.isBlank(this.getFilter().schemasInclusionPattern) ? "^.*$" : this.getFilter().schemasInclusionPattern)).bind(OracleCDCOriginStatement.SelectTablesFilteredParameters.table_inclusion.name(), StringUtils.isBlank(this.getFilter().tablesInclusionPattern) ? "^.*$" : this.getFilter().tablesInclusionPattern)).bind(OracleCDCOriginStatement.SelectTablesFilteredParameters.owner_exclusion.name(), StringUtils.isBlank(this.getFilter().schemasExclusionPattern) ? "^$" : this.getFilter().schemasExclusionPattern)).bind(OracleCDCOriginStatement.SelectTablesFilteredParameters.table_exclusion.name(), StringUtils.isBlank(this.getFilter().tablesExclusionPattern) ? "^$" : this.getFilter().tablesExclusionPattern)).bind(OracleCDCOriginStatement.SelectTablesFilteredParameters.case_mode.name(), this.getRealm().getConfiguration().oracle.caseSensitive ? "c" : "i")).mapToBean(TableObject.class).useStream(consumer);
         result.setHandle(handle);
         result.setQuery(query);
         return result;
      });
   }

   public OracleCDCOriginDatabaseFilterConfigurationBean getFilter() {
      return this.filter;
   }

   private class ResultConsumer implements StreamConsumer {
      private final ResultStreamConsumer consumer;

      protected ResultConsumer(StatementResult result, Consumer delegate) {
         this.consumer = new ResultStreamConsumer(result, delegate);
      }

      public void useStream(Stream stream) {
         stream.limit(SelectTablesFiltered.this.getLimit()).forEach(this.consumer);
      }
   }

   private static class ResultStreamConsumer implements Consumer {
      private final Consumer delegate;
      private final StatementResult result;

      protected ResultStreamConsumer(StatementResult result, Consumer delegate) {
         this.result = result;
         this.delegate = delegate;
      }

      public void accept(TableObject bean) {
         this.delegate.accept(bean);
         this.result.getRecords().incrementAndGet();
      }
   }
}
