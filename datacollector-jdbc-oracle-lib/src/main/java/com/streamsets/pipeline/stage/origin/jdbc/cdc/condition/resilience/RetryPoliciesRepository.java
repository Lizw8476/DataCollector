package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.resilience;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DatabaseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.RecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.RecoverableUncheckedException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ResilienceStatus;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import io.github.resilience4j.retry.RetryConfig;
import io.vavr.CheckedFunction0;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.function.Function;
import org.jdbi.v3.core.JdbiException;

public final class RetryPoliciesRepository {
   private static final int NO_RETRY = 1;
   private static final int NO_WAIT = 1;
   public static final RetryAgent DATABASE_CONNECTION;
   public static final RetryAgent LOGMINER_SESSION;

   static {
      DATABASE_CONNECTION = RetryPoliciesRepository.DatabaseConnection.POLICY;
      LOGMINER_SESSION = RetryPoliciesRepository.LogMinerSession.POLICY;
   }

   public static enum DatabaseConnection implements RetryAgent {
      POLICY(RetryConfig.custom().maxAttempts(12).waitDuration(Duration.of(5L, ChronoUnit.SECONDS)).failAfterMaxAttempts(true).build(), (result) -> {
         boolean retry = result == null;
         if (retry) {
            LogVault.debug(LogVault.$resilience, "Retrying Database Connection procedure due to an unavailable connection");
         } else {
            LogVault.trace(LogVault.$resilience, "No need to retry Database Connection procedure due to an unavailable connection");
         }

         return retry;
      }, (throwable) -> {
         boolean retry = throwable instanceof DatabaseException || throwable instanceof JdbiException || throwable instanceof SQLException || throwable instanceof RecoverableException || throwable instanceof RecoverableUncheckedException;
         if (retry) {
            LogVault.debug(LogVault.$resilience, "Retrying Database Connection procedure due to a recoverable exception");
         } else {
            LogVault.trace(LogVault.$resilience, "No need to retry Database Connection procedure due to a recoverable exception");
         }

         return retry;
      });

      private final RetryConfig configuration;
      private final Function resultCondition;
      private final Function exceptionCondition;

      private DatabaseConnection(RetryConfig configuration, Function resultCondition, Function exceptionCondition) {
         this.configuration = configuration;
         this.resultCondition = resultCondition;
         this.exceptionCondition = exceptionCondition;
      }

      public Connection retry(OracleCDCOriginRealm realm, CheckedFunction0 supplier) throws Throwable {
         return (Connection)this.retry(realm, this.configuration, realm.isProducing() && realm.isActive() ? realm.getConfiguration().resilience.databaseReconnectTries : 1, realm.isProducing() && realm.isActive() ? realm.getConfiguration().resilience.databaseReconnectInterval : 1, this.resultCondition, this.exceptionCondition, supplier, ResilienceStatus.DATABASE);
      }

      // $FF: synthetic method
      private static DatabaseConnection[] $values() {
         return new DatabaseConnection[]{POLICY};
      }
   }

   public static enum LogMinerSession implements RetryAgent {
      POLICY(RetryConfig.custom().maxAttempts(6).waitDuration(Duration.of(10L, ChronoUnit.SECONDS)).build(), (result) -> {
         boolean retry = result == null || !result.isPresent();
         if (retry) {
            LogVault.debug(LogVault.$resilience, "Retrying LogMiner Session prospect due to an unavailable connection");
         } else {
            LogVault.trace(LogVault.$resilience, "No need to retry LogMiner Session prospect due to an unavailable connection");
         }

         return retry;
      }, (throwable) -> {
         boolean retry = throwable instanceof DatabaseException || throwable instanceof JdbiException || throwable instanceof SQLException || throwable instanceof RecoverableException || throwable instanceof RecoverableUncheckedException;
         if (retry) {
            LogVault.debug(LogVault.$resilience, "Retrying LogMiner Session prospect due to a recoverable exception");
         } else {
            LogVault.trace(LogVault.$resilience, "No need to retry LogMiner Session prospect due to a recoverable exception");
         }

         return retry;
      });

      private final RetryConfig configuration;
      private final Function resultCondition;
      private final Function exceptionCondition;

      private LogMinerSession(RetryConfig configuration, Function resultCondition, Function exceptionCondition) {
         this.configuration = configuration;
         this.resultCondition = resultCondition;
         this.exceptionCondition = exceptionCondition;
      }

      public Optional retry(OracleCDCOriginRealm realm, CheckedFunction0 supplier) throws Throwable {
         return (Optional)this.retry(realm, this.configuration, realm.isProducing() && realm.isActive() ? realm.getConfiguration().resilience.logminerSessionRestartTries : 1, realm.isProducing() && realm.isActive() ? realm.getConfiguration().resilience.logminerSessionRestartInterval : 1, this.resultCondition, this.exceptionCondition, supplier, ResilienceStatus.LOGMINER);
      }

      // $FF: synthetic method
      private static LogMinerSession[] $values() {
         return new LogMinerSession[]{POLICY};
      }
   }
}
