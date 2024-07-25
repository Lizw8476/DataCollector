package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.RecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.function.OracleSystemValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.Instance;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.ArchivedLog;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.LatencyState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.CollectLogFilesWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.LogMinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MiningPhase;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.AppliedArchivedLogStatus;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleInstanceStatus;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Iterator;
import java.util.Optional;

public class LogMinerStandby extends LogMiner {
   private final CollectLogFilesWork work = new CollectLogFilesWork();

   public LogMinerStandby(OracleCDCOriginRealm realm, OracleCDCEventHandler eventHandler, LogMinerHandler dataHandler) {
      super(realm, eventHandler, dataHandler);
   }

   public void waitArchivedLogFiles(LogMinerWork logMinerWork) throws RecoverableException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.WAITING_ARCHIVED_LOGS);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      LocalDateTime start = LocalDateTime.now();

      for(LocalDateTime stop = start.plus((long)this.getRealm().getConfiguration().oracle.maxArchivedLogsWait, ChronoUnit.MILLIS); (start.isBefore(stop) || this.getRealm().getConfiguration().oracle.maxArchivedLogsWait == -1) && this.getRealm().isActive() && this.getRealm().isProducing() && this.getEventHandler().getTargetDisruptor().isActive(); start = LocalDateTime.now()) {
         try {
            this.getOracleInstances();
            boolean allInstancesReady = true;
            Iterator var5 = logMinerWork.getOracleInstances().iterator();

            while(var5.hasNext()) {
               Instance instance = (Instance)var5.next();
               if (instance.getStatus().equals(OracleInstanceStatus.OPEN.getCode())) {
                  LogVault.debug((LogVault)LogVault.$standby, (String)"Checking archived redo logs availability for Oracle instance: {}", (Object)instance);
                  LatencyState latencyState = OracleSystemValues.getLatencyState(this.getRealm(), SessionScope.ROOT, instance);
                  if (latencyState.getDatabaseAvailableChange().compareTo((BigDecimal)logMinerWork.getCurrentStopChange().get()) >= 0) {
                     LogVault.debug(LogVault.$standby, "Archived redo logs are available for Oracle instance: {} - {} - {}", instance, latencyState, logMinerWork.getCurrentStopChange().get());
                  } else {
                     allInstancesReady = false;
                     LogVault.debug(LogVault.$standby, "Archived redo logs are not yet available for Oracle instance: {} - {} - {}", instance, latencyState, logMinerWork.getCurrentStopChange().get());
                  }
               } else {
                  LogVault.warn((LogVault)LogVault.$standby, (String)"Oracle instance in a transient non reachable state. Correct Oracle CDC behavior cannot be 100% ensured. Consider informing your DBA, and stopping your pipeline while investigating: {}", (Object)instance);
               }
            }

            if (allInstancesReady) {
               return;
            }

            LogVault.info(LogVault.$standby, "Waiting for available archived redo logs: {} - {} ...", logMinerWork.getCurrentStartChange().get(), logMinerWork.getCurrentStopChange().get());
         } catch (StageError var9) {
            throw new StageException(var9.getErrorCode(), var9.getParameters());
         }

         try {
            Thread.sleep((long)this.getRealm().getConfiguration().tuning.availableArchivedLogsCheckFrequency);
         } catch (InterruptedException var8) {
            Thread.currentThread().interrupt();
            return;
         }
      }

      throw new StageException(OracleCDCOriginError.ORACLE_CDC_1035, new Object[0]);
   }

   public Optional collectLogFiles(LogMinerWork logMinerWork) throws RecoverableException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.COLLECTING_LOG_FILES);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      CollectLogFilesWork collectLogFilesWork = new CollectLogFilesWork();
      this.pollArchivedLogFiles(logMinerWork, collectLogFilesWork);
      return Optional.ofNullable(collectLogFilesWork);
   }

   public void pollArchivedLogFiles(LogMinerWork logMinerWork, CollectLogFilesWork collectLogFilesWork) throws RecoverableException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.POLLING_ARCHIVED_LOGS);
      LocalDateTime start = LocalDateTime.now();

      for(LocalDateTime stop = start.plus((long)this.getRealm().getConfiguration().oracle.maxArchivedLogsWait, ChronoUnit.MILLIS); (start.isBefore(stop) || this.getRealm().getConfiguration().oracle.maxArchivedLogsWait == -1) && this.getRealm().isActive() && this.getRealm().isProducing() && this.getEventHandler().getTargetDisruptor().isActive(); start = LocalDateTime.now()) {
         this.collectArchivedLogFiles(logMinerWork, collectLogFilesWork);
         boolean allArchivesLogsReady = true;
         Iterator var6 = collectLogFilesWork.getArchivedLogs().iterator();

         while(var6.hasNext()) {
            ArchivedLog archivedLog = (ArchivedLog)var6.next();
            if (!archivedLog.getLogApplied().equals(AppliedArchivedLogStatus.YES.getStatus())) {
               allArchivesLogsReady = false;
               LogVault.info((String)"Required Archived Log has not yet been applied, or its data file has not yet been updated: {}", (Object)archivedLog);
            }
         }

         if (allArchivesLogsReady) {
            return;
         }

         LogVault.info(LogVault.$standby, "Waiting for available applied archived redo logs...");

         try {
            Thread.sleep((long)this.getRealm().getConfiguration().tuning.availableArchivedLogsCheckFrequency);
         } catch (InterruptedException var8) {
            Thread.currentThread().interrupt();
            return;
         }
      }

      throw new StageException(OracleCDCOriginError.ORACLE_CDC_1136, new Object[0]);
   }
}
