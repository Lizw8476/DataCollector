package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.RecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.CollectLogFilesWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.LogMinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MiningPhase;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import java.time.LocalDateTime;
import java.util.Optional;

public class LogMinerPrimary extends LogMiner {
   private final CollectLogFilesWork work = new CollectLogFilesWork();

   public LogMinerPrimary(OracleCDCOriginRealm realm, OracleCDCEventHandler eventHandler, LogMinerHandler dataHandler) {
      super(realm, eventHandler, dataHandler);
   }

   public void waitArchivedLogFiles(LogMinerWork logMinerWork) throws RecoverableException {
   }

   public Optional collectLogFiles(LogMinerWork logMinerWork) throws RecoverableException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.COLLECTING_LOG_FILES);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      CollectLogFilesWork collectLogFilesWork = new CollectLogFilesWork();
      this.collectOnlineLogFiles(logMinerWork, collectLogFilesWork);
      this.pollArchivedLogFiles(logMinerWork, collectLogFilesWork);
      return Optional.ofNullable(collectLogFilesWork);
   }

   public void pollArchivedLogFiles(LogMinerWork logMinerWork, CollectLogFilesWork collectLogFilesWork) throws RecoverableException {
      this.collectArchivedLogFiles(logMinerWork, collectLogFilesWork);
   }
}
