package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DatabaseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.statement.Query;
import org.jdbi.v3.core.statement.StatementBuilder;

public class SelectLargeObjectColumnObjectId extends StatementExecutor {
   private String columnName;
   private Long tableObject;

   public SelectLargeObjectColumnObjectId(OracleCDCOriginRealm realm, SessionScope scope, String columnName, Long tableObject) {
      super(realm, scope, UNLIMITED);
      this.columnName = columnName;
      this.tableObject = tableObject;
   }

   public BigDecimal find() throws Exception {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional column;
      try {
         column = (Optional)this.getRepository().getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.SelectLargeObjectColumnObjectId.statement());
            Optional response = ((Query)((Query)((Query)((Query)query.setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(this.getFetchSize()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).bind(OracleCDCOriginStatement.SelectColumnObjectIdParameters.column_name.name(), this.columnName)).bind(OracleCDCOriginStatement.SelectColumnObjectIdParameters.table_object.name(), this.tableObject)).mapToBean(TableColumn.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!column.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0002, new Object[0]);
         }
      } catch (DatabaseException var8) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0003, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var8)});
      } finally {
         this.close(handleReference, queryReference);
      }

      return ((TableColumn)column.get()).getObject();
   }

   public void close(AtomicReference handle, AtomicReference query) {
      try {
         if (query.get() != null) {
            ((Query)query.get()).close();
         } else {
            LogVault.trace("SelectLargeObjectColumnObjectId query is null. No need to close it...");
         }
      } catch (Exception var5) {
         LogVault.trace((String)"Couldn't close SelectLargeObjectColumnObjectId query {}. You can ignore this message. SelectLargeObjectColumnObjectId and Query will self-close automatically.", (Object)(handle.get() == null ? "<null>" : ((Handle)handle.get()).toString()));
      }

      try {
         if (handle.get() != null) {
            ((Handle)handle.get()).close();
         } else {
            LogVault.trace("SelectLargeObjectColumnObjectId handle is null. No need to close it...");
         }
      } catch (Exception var4) {
         LogVault.trace((String)"Couldn't close SelectLargeObjectColumnObjectId handle {}. You can ignore this message. SelectLargeObjectColumnObjectId and Handle will self-close automatically.", (Object)(handle.get() == null ? "<null>" : ((Handle)handle.get()).toString()));
      }

      query.set(null);
      if (handle.get() != null) {
         ((Handle)handle.get()).setStatementBuilder(null);
      }

      handle.set(null);
   }
}
