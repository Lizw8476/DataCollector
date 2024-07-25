package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.function;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DatabaseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.OracleConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.DatabaseRoleValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.Instance;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.DatabaseState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.LatencyState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicReference;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.statement.Query;
import org.jdbi.v3.core.statement.StatementBuilder;

public abstract class OracleSystemValues {
   public static String getDatabaseInstance(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      try {
         String instance = realm.getDatabaseRepository(scope).getSession().getCatalog();
         return instance;
      } catch (SQLException | DatabaseException var4) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0034, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var4)});
      }
   }

   public static DatabaseState getCurrentDatabaseState(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional databaseState;
      try {
         databaseState = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetCurrentDatabaseState.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).mapToBean(DatabaseState.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!databaseState.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0014, new Object[0]);
         }
      } catch (DatabaseException var9) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0015, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)});
      } finally {
         close(handleReference, queryReference);
      }

      return (DatabaseState)databaseState.get();
   }

   public static String getTimeZoneFileVersion(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional timeZoneFileVersion;
      try {
         timeZoneFileVersion = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetTimeZoneFileVersion.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).mapTo(String.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!timeZoneFileVersion.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0039, new Object[0]);
         }
      } catch (DatabaseException var9) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0040, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)});
      } finally {
         close(handleReference, queryReference);
      }

      return (String)timeZoneFileVersion.get();
   }

   public static LatencyState getLatencyState(OracleCDCOriginRealm realm, SessionScope scope, Instance instance) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional latencyState;
      try {
         Map optionalBindings = new HashMap();
         if (instance != null) {
            optionalBindings.put(OracleCDCOriginStatement.GetLatencyParameters.thread.name(), instance.getThread().toPlainString());
         }

         latencyState = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(realm.getConfiguration().oracle.databaseRole == DatabaseRoleValues.PRIMARY ? (instance == null ? OracleCDCOriginStatement.GetPrimaryLatency.statement() : OracleCDCOriginStatement.GetPrimaryInstanceLatency.statement()) : (instance == null ? OracleCDCOriginStatement.GetStandbyLatency.statement() : OracleCDCOriginStatement.GetStandbyInstanceLatency.statement()));
            Optional response = ((Query)((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).bindMap(optionalBindings)).mapToBean(LatencyState.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!latencyState.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0035, new Object[0]);
         }
      } catch (DatabaseException var10) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0036, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var10)});
      } finally {
         close(handleReference, queryReference);
      }

      return (LatencyState)latencyState.get();
   }

   public static TimeZone getCurrentTimeZone(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional currentTimeZone;
      try {
         currentTimeZone = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetCurrentTimeZone.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).mapTo(String.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!currentTimeZone.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0028, new Object[0]);
         }
      } catch (DatabaseException var9) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0029, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)});
      } finally {
         close(handleReference, queryReference);
      }

      TimeZone timeZone;
      if (!((String)currentTimeZone.get()).startsWith(OracleConstants.PLUS) && !((String)currentTimeZone.get()).startsWith(OracleConstants.MINUS)) {
         timeZone = TimeZone.getTimeZone((String)currentTimeZone.get());
      } else {
         timeZone = TimeZone.getTimeZone(OracleConstants.GMT + (String)currentTimeZone.get());
      }

      return timeZone;
   }

   public static BigDecimal getCurrentDatabaseIncarnation(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional currentChange;
      try {
         currentChange = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetCurrentIncarnation.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).mapTo(BigDecimal.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!currentChange.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0012, new Object[0]);
         }
      } catch (DatabaseException var9) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0013, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)});
      } finally {
         close(handleReference, queryReference);
      }

      return (BigDecimal)currentChange.get();
   }

   public static LocalDateTime getCurrentDatabaseInstant(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional currentInstant;
      try {
         currentInstant = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetCurrentInstant.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).mapTo(LocalDateTime.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!currentInstant.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0037, new Object[0]);
         }
      } catch (DatabaseException var9) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0038, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)});
      } finally {
         close(handleReference, queryReference);
      }

      return (LocalDateTime)currentInstant.get();
   }

   public static LocalDateTime getCurrentDatabaseInstantPrecise(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional currentInstant;
      try {
         currentInstant = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetCurrentInstantPrecise.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).mapTo(LocalDateTime.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!currentInstant.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0004, new Object[0]);
         }
      } catch (DatabaseException var9) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0005, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)});
      } finally {
         close(handleReference, queryReference);
      }

      return (LocalDateTime)currentInstant.get();
   }

   public static BigDecimal getCurrentDatabaseSystemChange(OracleCDCOriginRealm realm, SessionScope scope) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional currentChange;
      try {
         currentChange = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetCurrentSystemChange.statement());
            Optional response = ((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).mapTo(BigDecimal.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!currentChange.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0002, new Object[0]);
         }
      } catch (DatabaseException var9) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0003, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)});
      } finally {
         close(handleReference, queryReference);
      }

      return (BigDecimal)currentChange.get();
   }

   public static BigDecimal getChangeFromInstant(OracleCDCOriginRealm realm, SessionScope scope, LocalDateTime instant) throws StageError {
      return getChangeFromInstant(realm, scope, RuntimeConstants.LOCAL_DATETIME_FORMATTER.format(instant));
   }

   public static BigDecimal getChangeFromInstant(OracleCDCOriginRealm realm, SessionScope scope, String instant) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional instantChange;
      try {
         instantChange = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetChangeFromInstant.statement());
            Optional response = ((Query)((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).bind(OracleCDCOriginStatement.GetChangeFromInstantParameters.instant.name(), instant)).mapTo(BigDecimal.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!instantChange.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_1028, new Object[0]);
         }
      } catch (DatabaseException var10) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_1029, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var10)});
      } finally {
         close(handleReference, queryReference);
      }

      return (BigDecimal)instantChange.get();
   }

   public static LocalDateTime getInstantFromChange(OracleCDCOriginRealm realm, SessionScope scope, BigDecimal change) throws StageError {
      AtomicReference handleReference = new AtomicReference();
      AtomicReference queryReference = new AtomicReference();

      Optional changeInstant;
      try {
         changeInstant = (Optional)realm.getDatabaseRepository(scope).getInterpreter().withHandle((handle) -> {
            Query query = handle.createQuery(OracleCDCOriginStatement.GetInstantFromChange.statement());
            Optional response = ((Query)((Query)((Query)query.setQueryTimeout(realm.getConfiguration().tuning.queryTimeoutSeconds)).setFetchSize(realm.getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), scope.comment)).bind(OracleCDCOriginStatement.GetInstantFromChangeParameters.change.name(), change)).mapTo(LocalDateTime.class).findOne();
            handleReference.set(handle);
            queryReference.set(query);
            return response;
         });
         if (!changeInstant.isPresent()) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_1030, new Object[0]);
         }
      } catch (DatabaseException var10) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_1031, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var10)});
      } finally {
         close(handleReference, queryReference);
      }

      return (LocalDateTime)changeInstant.get();
   }

   public static String timeZoneToGMT(String timeZone) {
      return OracleConstants.GMT + timeZone;
   }

   public static String timeZoneToUTC(String timeZone) {
      return OracleConstants.UTC + timeZone;
   }

   private static void close(AtomicReference handleReference, AtomicReference queryReference) {
      try {
         if (queryReference.get() != null) {
            ((Query)queryReference.get()).close();
         } else {
            LogVault.trace("OracleSystemValues query is null. No need to close it...");
         }
      } catch (Exception var4) {
         LogVault.trace((String)"Couldn't close OracleSystemValues query {}. You can ignore this message. OracleSystemValues and Query will self-close automatically.", (Object)(handleReference.get() == null ? "<null>" : handleReference.toString()));
      }

      try {
         if (handleReference.get() != null) {
            ((Handle)handleReference.get()).close();
         } else {
            LogVault.trace("OracleSystemValues handle is null. No need to close it...");
         }
      } catch (Exception var3) {
         LogVault.trace((String)"Couldn't close OracleSystemValues handle {}. You can ignore this message. OracleSystemValues and Handle will self-close automatically.", (Object)(handleReference.get() == null ? "<null>" : ((Handle)handleReference.get()).toString()));
      }

      queryReference.set(null);
      if (handleReference.get() != null) {
         ((Handle)handleReference.get()).setStatementBuilder(null);
      }

      handleReference.set(null);
   }
}
