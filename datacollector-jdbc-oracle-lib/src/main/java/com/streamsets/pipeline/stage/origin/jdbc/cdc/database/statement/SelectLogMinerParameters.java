package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerParameters;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.statement.Query;
import org.jdbi.v3.core.statement.StatementBuilder;

public class SelectLogMinerParameters extends StatementExecutor {
   public SelectLogMinerParameters(OracleCDCOriginRealm realm, SessionScope scope) {
      super(realm, scope, UNLIMITED);
   }

   public LogMinerParameters find() throws Exception {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional logMinerParameters;
      try {
         logMinerParameters = (Optional)this.getRepository().getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.SelectLogMinerParameters.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(this.getFetchSize()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).mapToBean(LogMinerParameters.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
      } finally {
         this.close(handleReference, queryReference);
      }

      return (LogMinerParameters)logMinerParameters.get();
   }

   public void close(AtomicReference handle, AtomicReference query) {
      try {
         if (query.get() != null) {
            ((Query)query.get()).close();
         } else {
            LogVault.trace("SelectLogMinerParameters query is null. No need to close it...");
         }
      } catch (Exception var5) {
         LogVault.trace((String)"Couldn't close SelectLogMinerParameters query {}. You can ignore this message. SelectLogMinerParameters and Query will self-close automatically.", (Object)(handle.get() == null ? "<null>" : ((Handle)handle.get()).toString()));
      }

      try {
         if (handle.get() != null) {
            ((Handle)handle.get()).close();
         } else {
            LogVault.trace("SelectLogMinerParameters handle is null. No need to close it...");
         }
      } catch (Exception var4) {
         LogVault.trace((String)"Couldn't close SelectLogMinerParameters handle {}. You can ignore this message. SelectLogMinerParameters and Handle will self-close automatically.", (Object)(handle.get() == null ? "<null>" : ((Handle)handle.get()).toString()));
      }

      query.set(null);
      if (handle.get() != null) {
         ((Handle)handle.get()).setStatementBuilder(null);
      }

      handle.set(null);
   }
}
