package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.companion.Formatter;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.OracleErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.LogMinerEventField;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.LogMinerEventType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.OracleCDCOriginEvent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DatabaseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.MagicNumberSessionException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.PipelineFinishedException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.RecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.RecoverableUncheckedException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.SessionIntegrityException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.UnrecoverableUncheckedException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.resilience.RetryPoliciesRepository;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.time.BatchAlarm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.time.TransactionAlarm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.OracleConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.function.OracleSystemValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.CallLogMinerAddLogFile;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.CallLogMinerEnd;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.CallLogMinerNewLogFile;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.CallLogMinerStart;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectAllOnlineRedoLogs;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectAllOracleInstances;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectArchivedRedoLogs;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectFullArchivedRedoLogs;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectFullOnlineRedoLogFiles;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectFullOnlineRedoLogs;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectLogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectLogMinerLogs;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectLogMinerParameters;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectOnlineRedoLogs;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.FetchValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerContentGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerMark;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerWindow;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerParameters;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.OnlineLog;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.Miner;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.MinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.CollectLogFilesWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.LogMinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.EventType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MiningPhase;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.NoticeType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.ContinuationFlag;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.LogMinerRowSignature;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginLandmark;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueue;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderMessageLogMiner;
import java.io.IOException;
import java.lang.invoke.SerializedLambda;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.jdbi.v3.core.JdbiException;

public abstract class LogMiner extends Miner {
   private final DictionaryMiner dictionaryMiner;
   private final OracleCDCEventHandler eventHandler;
   private final LogMinerHandler dataHandler;
   private final LogMinerWork work = new LogMinerWork();
   private LogMinerContentGroup logMinerContentGroup;
   private ReaderMessageLogMiner logMinerContentGroupMessage;
   private final BatchAlarm batchAlarm;
   private final TransactionAlarm transactionAlarm;

   public LogMiner(OracleCDCOriginRealm realm, OracleCDCEventHandler eventHandler, LogMinerHandler dataHandler) {
      super(realm);
      this.dictionaryMiner = (DictionaryMiner)(realm.getConfiguration().data.trackLobs() ? new DictionaryMinerLarge(realm, dataHandler) : new DictionaryMiner(realm, dataHandler));
      this.eventHandler = eventHandler;
      this.dataHandler = dataHandler;
      this.batchAlarm = new BatchAlarm(realm);
      this.transactionAlarm = new TransactionAlarm(realm);
   }

   public Optional mine() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.CONTENTS_FROM_LOGMINER);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      Optional work = Optional.ofNullable(new MinerWork());

      try {
         this.anchor();

         while(this.getRealm().isActive() && this.getRealm().isProducing() && this.getEventHandler().getTargetDisruptor().isActive()) {
            if (this.getRealm().isActive() && this.getRealm().isProducing()) {
               this.explore();
               this.heartBeat();
            }

            if (this.getRealm().isActive() && this.getRealm().isProducing()) {
               this.shift();
               this.heartBeat();
            }
         }

         return work;
      } catch (StageException var3) {
         throw var3;
      } catch (Throwable var4) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1019, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var4), var4});
      }
   }

   public void heartBeat() {
      ReaderMessageLogMiner message;
      if (this.batchAlarm.beep()) {
         message = new ReaderMessageLogMiner();
         message.setSignal(this.getDataHandler().getSignal().getAndIncrement());
         message.setType(EventType.NOTICE);
         message.setNotice(NoticeType.BATCH_TIMEOUT);
         this.eventHandler.getTargetQueue().publishEvent(this.eventHandler, message);
      }

      if (this.transactionAlarm.beep()) {
         message = new ReaderMessageLogMiner();
         message.setSignal(this.getDataHandler().getSignal().getAndIncrement());
         message.setType(EventType.NOTICE);
         message.setNotice(NoticeType.TRANSACTION_TIMEOUT);
         this.eventHandler.getTargetQueue().publishEvent(this.eventHandler, message);
      }

   }

   private Optional anchor() {
      OracleCDCOriginLandmark initialUncommittedLandmark = null;
      OracleCDCOriginLandmark initialCommittedLandmark = null;
      BigDecimal initialUncommittedChange = null;
      BigDecimal currentStartChange = null;
      BigDecimal currentStopChange = null;
      BigDecimal initialCommittedChange;
      if (((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).isEmpty()) {
         switch (this.getRealm().getConfiguration().oracle.startMode) {
            case CURRENT:
               initialCommittedChange = (BigDecimal)this.getDataHandler().getCurrentDatabaseChange().get();
               break;
            case CHANGE:
               initialCommittedChange = new BigDecimal(this.getRealm().getConfiguration().oracle.initialChange);
               break;
            case INSTANT:
               try {
                  initialCommittedChange = OracleSystemValues.getChangeFromInstant(this.getRealm(), SessionScope.ROOT, this.getRealm().getConfiguration().oracle.initialInstant);
                  break;
               } catch (StageError var8) {
                  throw new StageException(var8.getErrorCode(), var8.getParameters());
               }
            default:
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_0030, new Object[]{this.getRealm().getConfiguration().oracle.startMode.name()});
         }
      } else {
         initialUncommittedChange = ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).getPendingLandmarkChange();
         initialCommittedChange = ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).getCurrentLandmarkChange();
         if (!((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).isCurrentLandmarkEmpty()) {
            this.setCurrentLogMinerMark(new LogMinerMark(((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).getCurrentLandmark(), false));
         }

         if (!((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).isPendingLandmarkEmpty()) {
            this.setPendingLogMinerMark(new LogMinerMark(((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).getPendingLandmark(), true));
         }
      }

      currentStartChange = initialUncommittedChange != null ? initialUncommittedChange : initialCommittedChange;
      currentStopChange = this.span(currentStartChange);
      this.work.anchor(initialUncommittedChange, initialCommittedChange, currentStartChange, currentStopChange);
      this.avert(this.work);
      this.getRealm().getMeasures().getPipelineInitialChange().set(currentStartChange);
      return Optional.ofNullable(this.work);
   }

   private Optional shift() {
      if (LogVault.isTraceEnabled()) {
         LogVault.trace("Starting shift of LogMiner window: {} - {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()));
      }

      BigDecimal currentStartChange;
      if (this.work.getLogMinerChangeSlot().getChange().get() != null && ((BigDecimal)this.work.getLogMinerChangeSlot().getChange().get()).compareTo((BigDecimal)this.work.getCurrentStopChange().get()) < 0) {
         if (LogVault.isDebugEnabled()) {
            LogVault.debug("Using last fetched system change number as start change as is is smaller than defined stop change: <{} - {}> - {}. This is a safety measure to avoid data loss.", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()));
         }

         currentStartChange = (BigDecimal)this.work.getLogMinerChangeSlot().getChange().get();
         if (((LocalDateTime)this.work.getLogMinerChangeSlot().getInstant().get()).isBefore(LocalDateTime.now().minusMinutes(30L)) && LogVault.isTraceEnabled()) {
            LogVault.error("Anchored system change number has been hold for more than {} minutes ( {} - {} ). If this situation continues, there could be data loss due to missing redo logs. Please check database is operating normally and that operations are being generated regularly.", 30L, Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatLocalDateTime(this.work.getLogMinerChangeSlot().getInstant()));
         }

         if (((LocalDateTime)this.work.getLogMinerChangeSlot().getInstant().get()).isBefore(LocalDateTime.now().minusMinutes(2L))) {
            this.work.getLogMinerChangeSlot().incrementFactor(this.getRealm());
            LogVault.error("Anchored system change number has been hold for more than {} minutes ( {} - {} ). Scaling window by a factor of {}.", 2L, Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatLocalDateTime(this.work.getLogMinerChangeSlot().getInstant()), Math.pow((double)this.work.getLogMinerChangeSlot().getFactor().get(), 2.0));
         } else {
            this.work.getLogMinerChangeSlot().resetFactor(this.getRealm());
         }
      } else if (this.work.getLogMinerChangeSlot().getChange().get() == null) {
         LogVault.error("Anchored system change number not yet set ( {} - {} ). Scaling window by a factor of {}.", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Math.pow((double)this.work.getLogMinerChangeSlot().getFactor().get(), 2.0));
         currentStartChange = (BigDecimal)this.work.getCurrentStartChange().get();
         this.work.getLogMinerChangeSlot().incrementFactor(this.getRealm());
      } else {
         if (LogVault.isTraceEnabled()) {
            LogVault.trace("Doing standard shift of LogMiner window: {} - {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()));
         }

         currentStartChange = (BigDecimal)this.work.getCurrentStopChange().get();
         this.work.getLogMinerChangeSlot().resetFactor(this.getRealm());
      }

      BigDecimal currentStopChange = this.span(currentStartChange);
      if (LogVault.isTraceEnabled()) {
         LogVault.trace("Window after LogMiner window span: {} - {} - {} / {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatBigDecimal(currentStartChange), Formatter.formatBigDecimal(currentStopChange));
      }

      this.work.shift(currentStartChange, currentStopChange);
      this.avert(this.work);
      if (LogVault.isTraceEnabled()) {
         LogVault.trace("Ending shift of LogMiner window: {} - {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()));
      }

      return Optional.ofNullable(this.work);
   }

   private BigDecimal span(BigDecimal startChange) {
      if (LogVault.isTraceEnabled()) {
         LogVault.trace("Spanning change: {} - {} - {} / {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatBigDecimal(startChange));
      }

      BigDecimal stopChange;
      switch (this.getRealm().getConfiguration().oracle.windowMode) {
         case CHANGE:
            stopChange = this.work.getLogMinerChangeSlot().scale(startChange, this.getRealm().getConfiguration().oracle.windowChangeLength);
            if (LogVault.isTraceEnabled()) {
               LogVault.trace("Scaled change: {} - {} - {} / {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange));
            }

            try {
               BigDecimal currentChange = OracleSystemValues.getCurrentDatabaseSystemChange(this.getRealm(), SessionScope.ROOT);
               if (currentChange.compareTo(stopChange) <= 0) {
                  if (LogVault.isDebugEnabled(LogVault.$logminer)) {
                     LogVault.debug((LogVault)LogVault.$logminer, (String)"Stop change is out of range. Using current change -1 as stop change - {}", (Object)stopChange.toPlainString());
                  }

                  stopChange = currentChange.subtract(RuntimeConstants.CURRENT_SYSTEM_CHANGE_NUMBER_BACKTRACK);
                  if (LogVault.isTraceEnabled()) {
                     LogVault.trace("Scaled backtracked change: {} - {} - {} / {} - {} / {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange), Formatter.formatBigDecimal(currentChange));
                  }
               }
               break;
            } catch (StageError var9) {
               throw new StageException(var9.getErrorCode(), var9.getParameters());
            }
         case TIME:
            LocalDateTime stopInstant = null;

            try {
               LocalDateTime startInstant = OracleSystemValues.getInstantFromChange(this.getRealm(), SessionScope.ROOT, startChange);
               stopInstant = this.work.getLogMinerChangeSlot().scale(startInstant, (long)this.getRealm().getConfiguration().oracle.windowTimeLength);
               stopChange = OracleSystemValues.getChangeFromInstant(this.getRealm(), SessionScope.ROOT, stopInstant);
               if (LogVault.isTraceEnabled()) {
                  LogVault.trace("Scaled change: {} - {} - {} / {} - {} / {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange), Formatter.formatLocalDateTime(startInstant), Formatter.formatLocalDateTime(stopInstant));
               }
            } catch (JdbiException var10) {
               int oracleErrorNumber = OracleErrorResolver.getOracleErrorNumber((Throwable)var10);
               if (oracleErrorNumber == OracleError.NONE.getNumber()) {
                  throw var10;
               }

               if (oracleErrorNumber != OracleError.ORA_08186.getNumber()) {
                  throw var10;
               }

               if (LogVault.isDebugEnabled(LogVault.$logminer)) {
                  LogVault.debug((LogVault)LogVault.$logminer, (String)"Stop instant is out of range. Using current change as stop change - {}", (Object)RuntimeConstants.LOCAL_DATETIME_FORMATTER.format(stopInstant));
               }

               try {
                  stopChange = OracleSystemValues.getCurrentDatabaseSystemChange(this.getRealm(), SessionScope.ROOT);
                  if (LogVault.isTraceEnabled()) {
                     LogVault.trace("Scaled backtracked change: {} - {} - {} / {} - {} / {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal(this.work.getLogMinerChangeSlot().getChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange));
                  }
               } catch (StageError var8) {
                  throw new StageException(var8.getErrorCode(), var8.getParameters());
               }
            } catch (StageError var11) {
               throw new StageException(var11.getErrorCode(), var11.getParameters());
            }
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0031, new Object[]{this.getRealm().getConfiguration().oracle.startMode.name()});
      }

      return stopChange;
   }

   private LogMinerWork avert(LogMinerWork logMinerWork) {
      if (LogVault.isDebugEnabled()) {
         LogVault.debug((String)"Start holding on LogMiner window from {} to {}", (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
      }

      if (this.getRealm().getConfiguration().resilience.minimumDatabaseLag == 0) {
         return logMinerWork;
      } else {
         LocalDateTime currentDatabaseInstant;
         try {
            currentDatabaseInstant = OracleSystemValues.getCurrentDatabaseInstant(this.getRealm(), SessionScope.ROOT);
            if (LogVault.isTraceEnabled()) {
               LogVault.trace((String)"Avert algorithm: Current database instant is {}", (Object)currentDatabaseInstant);
            }
         } catch (Exception var15) {
            LogVault.error((String)"Unable to get current database time. Skipping orphan operations recovery: {} - {}", (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
            return logMinerWork;
         }

         BigDecimal currentDatabaseChange;
         try {
            currentDatabaseChange = OracleSystemValues.getCurrentDatabaseSystemChange(this.getRealm(), SessionScope.ROOT);
            if (LogVault.isTraceEnabled()) {
               LogVault.trace((String)"Avert algorithm: Current database change is {}", (Object)currentDatabaseInstant);
            }
         } catch (Exception var12) {
            LogVault.error((String)"Unable to get current database change. Skipping orphan operations recovery: {} - {}", (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
            return logMinerWork;
         }

         LocalDateTime startInstant = null;
         if (logMinerWork.getCurrentStartChange().isPresent()) {
            try {
               startInstant = OracleSystemValues.getInstantFromChange(this.getRealm(), SessionScope.ROOT, (BigDecimal)logMinerWork.getCurrentStartChange().get());
               if (LogVault.isTraceEnabled()) {
                  LogVault.trace((String)"Avert algorithm: Start instant from start change {} is {}", (Object)Formatter.formatLocalDateTime(startInstant), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()));
               }
            } catch (Exception var11) {
               LogVault.error((String)"Unable to get a database instant from given start change. Skipping orphan operations recovery: {} - {}", (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
               return logMinerWork;
            }

            LocalDateTime stopInstant = null;
            if (logMinerWork.getCurrentStopChange().isPresent()) {
               try {
                  stopInstant = OracleSystemValues.getInstantFromChange(this.getRealm(), SessionScope.ROOT, (BigDecimal)logMinerWork.getCurrentStopChange().get());
                  if (LogVault.isTraceEnabled()) {
                     LogVault.trace((String)"Avert algorithm: Stop instant from stop change {} is {}", (Object)Formatter.formatLocalDateTime(stopInstant), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
                  }
               } catch (Exception var10) {
                  LogVault.error((String)"Unable to get a database instant from given stop change. Skipping orphan operations recovery: {} - {}", (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
                  return logMinerWork;
               }

               if (stopInstant.isBefore(startInstant)) {
                  LogVault.debug("Stop instant from stop change is before start instant from start change. Skipping orphan operations recovery: {} - {} :: {} - {}", Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()), Formatter.formatLocalDateTime(startInstant), Formatter.formatLocalDateTime(stopInstant));
                  return logMinerWork;
               } else {
                  LogMinerWindow logMinerWindow = new LogMinerWindow(startInstant, stopInstant);
                  logMinerWindow = backtrack(logMinerWindow, currentDatabaseInstant, (long)this.getRealm().getConfiguration().resilience.minimumDatabaseLag, true);
                  BigDecimal startChange = null;

                  try {
                     startChange = OracleSystemValues.getChangeFromInstant(this.getRealm(), SessionScope.ROOT, logMinerWindow.startInstant);
                     if (LogVault.isTraceEnabled()) {
                        LogVault.trace((String)"Avert algorithm: Getting start change {} from LogMiner window {}", (Object)Formatter.formatBigDecimal(startChange), (Object)Formatter.formatLocalDateTime(currentDatabaseInstant));
                     }
                  } catch (Exception var14) {
                     LogVault.error("Unable to get a database change from given start instant. Skipping orphan operations recovery: {} - {} :: {}", Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()), logMinerWindow);
                     return logMinerWork;
                  }

                  BigDecimal stopChange = null;

                  try {
                     stopChange = OracleSystemValues.getChangeFromInstant(this.getRealm(), SessionScope.ROOT, logMinerWindow.stopInstant);
                     if (LogVault.isTraceEnabled()) {
                        LogVault.trace((String)"Avert algorithm: Getting start change {} from LogMiner window {}", (Object)Formatter.formatBigDecimal(stopChange), (Object)Formatter.formatLocalDateTime(currentDatabaseInstant));
                     }
                  } catch (Exception var13) {
                     LogVault.error("Unable to get a database change from given stop instant. Skipping orphan operations recovery: {} - {} :: {}", Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()), logMinerWindow);
                     return logMinerWork;
                  }

                  if (startChange.compareTo((BigDecimal)logMinerWork.getCurrentStartChange().get()) < 0) {
                     LogVault.debug(LogVault.$window, "LogMiner provided too old an start change. Recalibrating start change with current start change: {} - {} :: {} - {} :: {} - {} :: {}", Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange), Formatter.formatLocalDateTime(currentDatabaseInstant), Formatter.formatBigDecimal(currentDatabaseChange), logMinerWindow);
                     startChange = (BigDecimal)logMinerWork.getCurrentStartChange().get();
                  }

                  if (stopChange.compareTo(startChange) < 0) {
                     LogVault.debug("Stop change from stop instant is before start change from start instant. Skipping orphan operations recovery: {} - {} :: {} - {} :: {} - {} :: {}", Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange), Formatter.formatLocalDateTime(currentDatabaseInstant), Formatter.formatBigDecimal(currentDatabaseChange), logMinerWindow);
                     return logMinerWork;
                  } else if (stopChange.compareTo(currentDatabaseChange) > 0) {
                     LogVault.debug("Stop change from stop instant is after current database system change. Skipping orphan operations recovery: {} - {} :: {} - {} :: {} - {} - {}", Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange), Formatter.formatLocalDateTime(currentDatabaseInstant), Formatter.formatBigDecimal(currentDatabaseChange), logMinerWindow);
                     return logMinerWork;
                  } else {
                     LogVault.debug("End holding on LogMiner window from {} to {} :: {} - {} :: {} - {} - {}", Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()), Formatter.formatBigDecimal(startChange), Formatter.formatBigDecimal(stopChange), Formatter.formatLocalDateTime(currentDatabaseInstant), Formatter.formatBigDecimal(currentDatabaseChange), logMinerWindow);
                     logMinerWork.shift(startChange, stopChange);
                     return logMinerWork;
                  }
               }
            } else {
               LogVault.error((String)"No stop instant was given. Skipping orphan operations recovery: {} - {}", (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
               return logMinerWork;
            }
         } else {
            LogVault.error((String)"No start instant was given. Skipping orphan operations recovery: {} - {}", (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(logMinerWork.getCurrentStopChange()));
            return logMinerWork;
         }
      }
   }

   @VisibleForTesting
   public static LogMinerWindow backtrack(LogMinerWindow logMinerWindow, LocalDateTime currentDatabaseInstant, long minimumDatabaseLag, boolean withPause) {
      if (LogVault.isTraceEnabled()) {
         LogVault.trace((String)"Avert algorithm: Backtracking LogMiner window {} - {}", (Object)logMinerWindow, (Object)minimumDatabaseLag);
      }

      LocalDateTime edgeStopInstant = currentDatabaseInstant.minusSeconds(minimumDatabaseLag + 1L);
      if (LogVault.isTraceEnabled()) {
         LogVault.trace((String)"Avert algorithm: Using edge stop instant {}", (Object)Formatter.formatLocalDateTime(edgeStopInstant));
      }

      if (logMinerWindow.startInstant.isBefore(edgeStopInstant)) {
         if (logMinerWindow.stopInstant.isBefore(edgeStopInstant)) {
            logMinerWindow.sleepTimeToLag = 0L;
            if (LogVault.isTraceEnabled()) {
               LogVault.trace((String)"Avert algorithm: LogMiner window stop instant not adjusted {}", (Object)logMinerWindow);
            }
         } else {
            logMinerWindow.sleepTimeToLag = 0L;
            logMinerWindow.stopInstant = edgeStopInstant.minusSeconds(1L);
            if (LogVault.isTraceEnabled()) {
               LogVault.trace((String)"Avert algorithm: LogMiner window stop instant adjusted to limit {}", (Object)logMinerWindow);
            }
         }
      } else if (logMinerWindow.startInstant.isEqual(edgeStopInstant)) {
         logMinerWindow.sleepTimeToLag = 1L;
         logMinerWindow.stopInstant = edgeStopInstant;
         if (LogVault.isTraceEnabled()) {
            LogVault.trace((String)"Avert algorithm: LogMiner window stop instant adjusted to edge {}", (Object)logMinerWindow);
         }
      } else {
         logMinerWindow.sleepTimeToLag = Duration.between(currentDatabaseInstant, logMinerWindow.startInstant.plusSeconds(minimumDatabaseLag + 1L + 1L)).toMillis() / 1000L;
         logMinerWindow.stopInstant = logMinerWindow.startInstant;
         if (LogVault.isTraceEnabled()) {
            LogVault.trace((String)"Avert algorithm: LogMiner window stop instant adjusted to start {}", (Object)logMinerWindow);
         }
      }

      if (logMinerWindow.sleepTimeToLag > 0L) {
         LogVault.debug("Waiting {} seconds to create a new LogMiner session from and orphaned one as stop time is after boundary lag - Start Time: '{}' - Stop Time: '{}' - Edge Time: '{}' - Database Time: {}", logMinerWindow.sleepTimeToLag, Formatter.formatLocalDateTime(logMinerWindow.startInstant), Formatter.formatLocalDateTime(logMinerWindow.stopInstant), Formatter.formatLocalDateTime(edgeStopInstant), Formatter.formatLocalDateTime(currentDatabaseInstant));
         if (withPause) {
            try {
               TimeUnit.SECONDS.sleep(logMinerWindow.sleepTimeToLag + 1L);
            } catch (InterruptedException var7) {
               LogVault.warn("LogMiner mining was interrupted while waiting before starting a new LogMiner session from and orphaned one...");
               Thread.currentThread().interrupt();
            }
         }
      } else {
         LogVault.debug("No need to wait to create a new LogMiner session from and orphaned one... - Start Time: '{}' - Stop Time: '{}' - Edge Time: '{}' - Database Time: {}", Formatter.formatLocalDateTime(logMinerWindow.startInstant), Formatter.formatLocalDateTime(logMinerWindow.stopInstant), Formatter.formatLocalDateTime(edgeStopInstant), Formatter.formatLocalDateTime(currentDatabaseInstant));
      }

      if (LogVault.isTraceEnabled()) {
         LogVault.trace((String)"Avert algorithm: Backtracking LogMiner produced window {} - {}", (Object)logMinerWindow, (Object)minimumDatabaseLag);
      }

      return logMinerWindow;
   }

   private Optional explore() throws RecoverableException, SessionIntegrityException, MagicNumberSessionException {
      Optional work = Optional.empty();
      int oracleDatabaseExceptionRetries = 0;

      while(this.getRealm().isActive() && this.getRealm().isProducing() && this.getEventHandler().getTargetDisruptor().isActive()) {
         try {
            work = this.prospect();
            break;
         } catch (MagicNumberSessionException | SessionIntegrityException var7) {
         } catch (Throwable var8) {
            Optional optionalOracleDatabaseException = DataCollectorErrorResolver.getOracleDatabaseException(var8);
            if (!optionalOracleDatabaseException.isPresent()) {
               throw var8;
            }

            if ((long)oracleDatabaseExceptionRetries > RuntimeConstants.ORACLE_EXCEPTION_MAX_RETRIES) {
               throw var8;
            }

            ++oracleDatabaseExceptionRetries;
            LogVault.error("Main prospect process raised a database exception. Retrying prospect {} out of {} ...", oracleDatabaseExceptionRetries, RuntimeConstants.ORACLE_EXCEPTION_MAX_RETRIES, var8);

            try {
               Thread.sleep(RuntimeConstants.ORACLE_EXCEPTION_RETRY_WAIT_TIME);
            } catch (InterruptedException var6) {
               LogVault.error("Task 'explore' in Oracle database retry state interrupted. Exiting procedure.");
               Thread.currentThread().interrupt();
            }
         }
      }

      return work;
   }

   private Optional prospect() throws RecoverableException, SessionIntegrityException, MagicNumberSessionException {
      try {
         return (Optional)RetryPoliciesRepository.LOGMINER_SESSION.retry(this.getRealm(), () -> {
            Stream prospectChain = Stream.of(this::endLogMinerSession, this::assembleLogList, this::checkLogList, this::setupLogMinerSession, this::startLogMinerSession, this::describeLogMinerSession, this::craftLogMinerContents, this::checkLogMinerSession, this::ingestLogMinerContents, this::endLogMinerSession, this::resetLogMinerWork);
            AtomicBoolean notified = new AtomicBoolean(false);
            prospectChain.forEach((supplier) -> {
               if (this.getRealm().isActive() && this.getRealm().isProducing() && !this.work.getAborted().get()) {
                  Optional var3 = (Optional)supplier.get();
               } else if (!notified.get()) {
                  notified.set(true);
                  LogVault.info(LogVault.$redolog, "Pipeline has been stopped. Cancelling LogMiner contents extraction chain...:");
               }

            });
            return Optional.ofNullable(this.work);
         });
      } catch (SessionIntegrityException var2) {
         throw var2;
      } catch (MagicNumberSessionException var3) {
         throw var3;
      } catch (StageException var4) {
         throw var4;
      } catch (JdbiException | SQLException | DatabaseException var5) {
         throw new RecoverableException(var5);
      } catch (Throwable var6) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1020, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var6), var6});
      }
   }

   public Optional assembleLogList() throws RecoverableUncheckedException {
      try {
         this.waitArchivedLogFiles(this.work);
         this.work.updateLogList(this.collectLogFiles(this.work));
      } catch (RecoverableException var2) {
         throw new RecoverableUncheckedException(var2);
      }

      return Optional.ofNullable(this.work);
   }

   public abstract void waitArchivedLogFiles(LogMinerWork var1) throws RecoverableException;

   public abstract void pollArchivedLogFiles(LogMinerWork var1, CollectLogFilesWork var2) throws RecoverableException;

   public abstract Optional collectLogFiles(LogMinerWork var1) throws RecoverableException;

   protected void collectOnlineLogFiles(LogMinerWork logMinerWork, CollectLogFilesWork collectLogFilesWork) throws RecoverableException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.COLLECTING_LOG_FILES);

      try {
         collectLogFilesWork.getOnlineLogs().clear();
         SelectOnlineRedoLogs selectOnlineRedoLogs = new SelectOnlineRedoLogs(this.getRealm(), SessionScope.ROOT, (BigDecimal)logMinerWork.getCurrentStartChange().get(), (BigDecimal)logMinerWork.getCurrentStopChange().get());
         StatementResult resultOnlineRedoLogs = selectOnlineRedoLogs.query((data) -> {
            collectLogFilesWork.getOnlineLogs().add(data);
         });
         if (resultOnlineRedoLogs != null) {
            resultOnlineRedoLogs.close();
         }

      } catch (StageException var5) {
         throw var5;
      } catch (JdbiException | SQLException | DatabaseException var6) {
         throw new RecoverableException(var6);
      } catch (Throwable var7) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var7);
         if (stageException != null) {
            throw stageException;
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1123, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var7), var7});
         }
      }
   }

   protected void collectArchivedLogFiles(LogMinerWork logMinerWork, CollectLogFilesWork collectLogFilesWork) throws RecoverableException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.COLLECTING_LOG_FILES);

      try {
         collectLogFilesWork.getArchivedLogs().clear();
         SelectArchivedRedoLogs selectArchivedRedoLogs = new SelectArchivedRedoLogs(this.getRealm(), SessionScope.ROOT, (BigDecimal)logMinerWork.getCurrentStartChange().get(), (BigDecimal)logMinerWork.getCurrentStopChange().get());
         StatementResult resultOnlineRedoLogs = selectArchivedRedoLogs.query((data) -> {
            collectLogFilesWork.getArchivedLogs().add(data);
         });
         if (resultOnlineRedoLogs != null) {
            resultOnlineRedoLogs.close();
         }

      } catch (StageException var5) {
         throw var5;
      } catch (JdbiException | SQLException | DatabaseException var6) {
         throw new RecoverableException(var6);
      } catch (Throwable var7) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var7);
         if (stageException != null) {
            throw stageException;
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1124, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var7), var7});
         }
      }
   }

   public Optional checkLogList() throws RecoverableUncheckedException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.COLLECTING_LOG_FILES);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      if (this.work.getOnlineLogs().isEmpty() && this.work.getStandbyLogs().isEmpty() && this.work.getArchivedLogs().isEmpty()) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1036, new Object[]{Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange())});
      } else {
         return Optional.empty();
      }
   }

   protected void getOracleInstances() throws RecoverableException {
      try {
         this.work.getOracleInstances().clear();
         SelectAllOracleInstances selectAllOracleInstances = new SelectAllOracleInstances(this.getRealm(), SessionScope.ROOT);
         StatementResult resultAllOracleInstances = selectAllOracleInstances.query((data) -> {
            this.work.getOracleInstances().add(data);
         });
         if (resultAllOracleInstances != null) {
            resultAllOracleInstances.close();
         }

      } catch (StageException var3) {
         throw var3;
      } catch (JdbiException | SQLException | DatabaseException var4) {
         throw new RecoverableException(var4);
      } catch (Throwable var5) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var5);
         if (stageException != null) {
            throw stageException;
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1125, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var5), var5});
         }
      }
   }

   public Optional setupLogMinerSession() throws RecoverableUncheckedException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.SETTING_UP_LOGMINER_SESSION);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      AtomicBoolean first = new AtomicBoolean(true);
      this.work.getOnlineLogs().forEach((log) -> {
         if (this.getRealm().isActive() && this.getRealm().isProducing()) {
            boolean added = this.addLogMinerSessionFile(first, log.getFileMember());
            if (added) {
               first.set(false);
               this.work.getAddedOnlineLogs().add(log);
            }

         } else {
            LogVault.info(LogVault.$redolog, "Pipeline has been stopped. Aborting LogMiner session setup...");
            this.work.getAborted().set(true);
         }
      });
      this.work.getArchivedLogs().forEach((log) -> {
         if (this.getRealm().isActive() && this.getRealm().isProducing()) {
            boolean added = this.addLogMinerSessionFile(first, log.getLogName());
            if (added) {
               first.set(false);
               this.work.getAddedArchivedLogs().add(log);
            }

         } else {
            LogVault.info(LogVault.$redolog, "Pipeline has been stopped. Aborting LogMiner session setup...");
            this.work.getAborted().set(true);
         }
      });
      return Optional.ofNullable(this.work);
   }

   private boolean addLogMinerSessionFile(AtomicBoolean first, String file) throws RecoverableUncheckedException {
      boolean added = true;

      try {
         if (first.get()) {
            (new CallLogMinerNewLogFile(this.getRealm(), SessionScope.ROOT, file)).call();
         } else {
            (new CallLogMinerAddLogFile(this.getRealm(), SessionScope.ROOT, file)).call();
         }
      } catch (StageException var6) {
         throw var6;
      } catch (SQLException | JdbiException var7) {
         int oracleErrorNumber = OracleErrorResolver.getOracleErrorNumber((Throwable)var7);
         if (oracleErrorNumber != OracleError.NONE.getNumber()) {
            if (oracleErrorNumber != OracleError.ORA_01289.getNumber()) {
               throw new RecoverableUncheckedException(var7);
            }

            added = false;
            if (LogVault.isDebugEnabled(LogVault.$logminer)) {
               LogVault.debug((LogVault)LogVault.$logminer, (String)"Log file {} was already added to LogMiner session setup", (Object)file);
            }
         }
      } catch (Throwable var8) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var8);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1021, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var8), var8});
      }

      return added;
   }

   public Optional startLogMinerSession() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.STARTING_LOGMINER_SESSION);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      boolean interrupted = false;

      try {
         if (this.getRealm().isActive() && this.getRealm().isProducing() && this.getRealm().getConfiguration().resilience.waitTimeBeforeStart > 0) {
            try {
               Thread.sleep((long)this.getRealm().getConfiguration().resilience.waitTimeBeforeStart);
            } catch (InterruptedException var5) {
               LogVault.warn("LogMiner mining was interrupted while waiting before starting a new LogMiner session...");
               Thread.currentThread().interrupt();
               interrupted = true;
            }
         }

         if (this.getRealm().isActive() && this.getRealm().isProducing() && !interrupted) {
            (new CallLogMinerStart(this.getRealm(), SessionScope.ROOT, this.getRealm().getConfiguration().workbench.useOnlineCatalog, this.work.getCurrentStartChange(), this.work.getCurrentStopChange())).call();
         }

         if (this.getRealm().isActive() && this.getRealm().isProducing() && !interrupted && this.getRealm().getConfiguration().resilience.waitTimeAfterStart > 0) {
            try {
               Thread.sleep((long)this.getRealm().getConfiguration().resilience.waitTimeAfterStart);
            } catch (InterruptedException var4) {
               LogVault.warn("LogMiner mining was interrupted while waiting after starting a new LogMiner session...");
               Thread.currentThread().interrupt();
            }
         }
      } catch (StageException var6) {
         throw var6;
      } catch (SQLException | JdbiException var7) {
         throw new RecoverableUncheckedException(var7);
      } catch (Throwable var8) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var8);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1022, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var8), var8});
      }

      return Optional.ofNullable(this.work);
   }

   public Optional describeLogMinerSession() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.DESCRIBING_LOGMINER_SESSION);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      EventRecord eventRecord = null;
      if (this.getRealm().getConfiguration().oracle.trackLogMinerSessions && OracleCDCOriginEvent.enabled(this.getRealm())) {
         eventRecord = this.getDataHandler().getEventPublisher().composeEvent(LogMinerEventType.STARTED);
      }

      this.describeLogMinerSessionParameters(eventRecord);
      this.describeLogMinerSessionLogs(eventRecord);
      if (this.getRealm().getConfiguration().oracle.trackLogMinerSessions && OracleCDCOriginEvent.enabled(this.getRealm())) {
         BatchContext batchContext = this.getRealm().getContext().startBatch();
         batchContext.toEvent(eventRecord);
         if (!this.getRealm().getContext().processBatch(batchContext)) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1161, new Object[0]);
         }
      }

      this.monitorRedoLogs();
      return Optional.ofNullable(this.work);
   }

   public Optional describeLogMinerSessionParameters(EventRecord eventRecord) {
      try {
         this.getRealm().getMeasures().getSessionStartChange().set((BigDecimal)this.work.getCurrentStartChange().get());
         this.getRealm().getMeasures().getSessionEndChange().set((BigDecimal)this.work.getCurrentStopChange().get());
         this.getRealm().getMeasures().getSessionAnchoredChange().set((BigDecimal)this.work.getLogMinerChangeSlot().getChange().get());
         this.getRealm().getMeasures().getSessionAnchoredInstant().set((LocalDateTime)this.work.getLogMinerChangeSlot().getInstant().get());
         LogMinerParameters logMinerParameters = (new SelectLogMinerParameters(this.getRealm(), SessionScope.ROOT)).find();
         this.getRealm().getMeasures().getLogminerStartDate().set(logMinerParameters.getStartDate());
         this.getRealm().getMeasures().getLogminerRequiredStartDate().set(logMinerParameters.getRequiredStartDate());
         this.getRealm().getMeasures().getLogminerEndDate().set(logMinerParameters.getEndDate());
         this.getRealm().getMeasures().getLogminerStartChange().set(logMinerParameters.getStartChange());
         this.getRealm().getMeasures().getLogminerRequiredStartChange().set(logMinerParameters.getRequiredStartChange());
         this.getRealm().getMeasures().getLogminerEndChange().set(logMinerParameters.getEndChange());
         this.getRealm().getMeasures().getLogminerOptions().set(logMinerParameters.getOptions());
         this.getRealm().getMeasures().getLogminerInfo().set(logMinerParameters.getInfo());
         this.getRealm().getMeasures().getLogminerStatus().set(logMinerParameters.getStatus());
         this.getRealm().getMeasures().getLogminerContainer().set(logMinerParameters.getContainer());
         if (eventRecord != null) {
            eventRecord.set(Field.create(logMinerParameters.toMap()));
         }

         if (LogVault.isTraceEnabled(LogVault.$logminer)) {
            LogVault.trace((LogVault)LogVault.$logminer, (String)"Current LogMiner session parameters: {}", (Object)logMinerParameters);
         }
      } catch (StageException var4) {
         throw var4;
      } catch (JdbiException | SQLException | DatabaseException var5) {
         throw new RecoverableUncheckedException(var5);
      } catch (Throwable var6) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var6);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1024, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var6), var6});
      }

      return Optional.ofNullable(this.work);
   }

   public Optional describeLogMinerSessionLogs(EventRecord eventRecord) {
      try {
         List logsList = new ArrayList();
         List logFilesList = new ArrayList();
         SelectLogMinerLogs selectLogMinerLogs = new SelectLogMinerLogs(this.getRealm(), SessionScope.ROOT);
         StatementResult resultLogMinerLogs = selectLogMinerLogs.query((data) -> {
            logsList.add(data.getFileName());
            if (eventRecord != null) {
               logFilesList.add(Field.create(data.getFileName()));
            }

            if (LogVault.isTraceEnabled(LogVault.$logminer)) {
               LogVault.trace((LogVault)LogVault.$logminer, (String)"Current LogMiner session loaded log file: {}", (Object)data);
            }

         });
         if (resultLogMinerLogs != null) {
            resultLogMinerLogs.close();
         }

         if (eventRecord != null) {
            eventRecord.set(LogMinerEventField.LOG_FILES.getLabel(), Field.create(logFilesList));
         }

         this.getRealm().getMeasures().getLogsList().set(logsList);
      } catch (StageException var6) {
         throw var6;
      } catch (JdbiException | SQLException | DatabaseException var7) {
         throw new RecoverableUncheckedException(var7);
      } catch (Throwable var8) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var8);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1025, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var8), var8});
      }

      return Optional.ofNullable(this.work);
   }

   public Optional monitorRedoLogs() {
      this.monitorOnlineRedoLogs();
      this.monitorArchivedRedoLogs();
      this.monitorOnlineRedoLogFiles();
      return Optional.ofNullable(this.work);
   }

   public Optional monitorOnlineRedoLogs() {
      if (LogVault.isTraceEnabled(LogVault.$onlineredolog)) {
         try {
            LogVault.trace((LogVault)LogVault.$onlineredolog, (String)"Showing available online redo logs when ingesting window: < {} > to < {} >", (Object)Formatter.formatBigDecimal(this.work.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
            SelectFullOnlineRedoLogs selectFullOnlineRedoLogs = new SelectFullOnlineRedoLogs(this.getRealm(), SessionScope.ROOT);
            StatementResult resultSelectFullOnlineRedoLogs = selectFullOnlineRedoLogs.query((data) -> {
               LogVault.trace((LogVault)LogVault.$onlineredolog, (String)"Online Redo Log: {}", (Object)data);
            });
            if (resultSelectFullOnlineRedoLogs != null) {
               resultSelectFullOnlineRedoLogs.close();
            }
         } catch (StageException var3) {
            throw var3;
         } catch (JdbiException | SQLException | DatabaseException var4) {
            throw new RecoverableUncheckedException(var4);
         } catch (Throwable var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1167, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var5), var5});
         }
      }

      return Optional.ofNullable(this.work);
   }

   public Optional monitorArchivedRedoLogs() {
      if (LogVault.isTraceEnabled(LogVault.$archivedredolog)) {
         try {
            LogVault.trace((LogVault)LogVault.$archivedredolog, (String)"Showing available archived redo logs when ingesting window: < {} > to < {} >", (Object)Formatter.formatBigDecimal(this.work.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
            SelectFullArchivedRedoLogs selectFullArchivedRedoLogs = new SelectFullArchivedRedoLogs(this.getRealm(), SessionScope.ROOT);
            StatementResult resultSelectFullArchivedRedoLogs = selectFullArchivedRedoLogs.query((data) -> {
               LogVault.trace((LogVault)LogVault.$archivedredolog, (String)"Archived Redo Log: {}", (Object)data);
            });
            if (resultSelectFullArchivedRedoLogs != null) {
               resultSelectFullArchivedRedoLogs.close();
            }
         } catch (StageException var3) {
            throw var3;
         } catch (JdbiException | SQLException | DatabaseException var4) {
            throw new RecoverableUncheckedException(var4);
         } catch (Throwable var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1168, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var5), var5});
         }
      }

      return Optional.ofNullable(this.work);
   }

   public Optional monitorOnlineRedoLogFiles() {
      if (LogVault.isTraceEnabled(LogVault.$onlineredologfile)) {
         try {
            LogVault.trace((LogVault)LogVault.$onlineredologfile, (String)"Showing available online redo log files when ingesting window: < {} > to < {} >", (Object)Formatter.formatBigDecimal(this.work.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
            SelectFullOnlineRedoLogFiles selectFullOnlineRedoLogFiles = new SelectFullOnlineRedoLogFiles(this.getRealm(), SessionScope.ROOT);
            StatementResult resultSelectFullOnlineRedoLogFiles = selectFullOnlineRedoLogFiles.query((data) -> {
               LogVault.trace((LogVault)LogVault.$onlineredologfile, (String)"Online Redo Log File: {}", (Object)data);
            });
            if (resultSelectFullOnlineRedoLogFiles != null) {
               resultSelectFullOnlineRedoLogFiles.close();
            }
         } catch (StageException var3) {
            throw var3;
         } catch (JdbiException | SQLException | DatabaseException var4) {
            throw new RecoverableUncheckedException(var4);
         } catch (Throwable var5) {
            StageException stageException = DataCollectorErrorResolver.getStageException(var5);
            if (stageException != null) {
               throw stageException;
            }

            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1169, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var5), var5});
         }
      }

      return Optional.ofNullable(this.work);
   }

   public Optional preparePartitioning() {
      this.dictionaryMiner.mineTablePartitions();
      this.dictionaryMiner.mineTableSubPartitions();
      return Optional.ofNullable(this.work);
   }

   public Optional prepareCatalog() {
      this.getRealm().getDatabaseCatalog().prepare(this.getRealm());
      return Optional.ofNullable(this.work);
   }

   public Optional craftLogMinerContents() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.CRAFTING_LOGMINER_CONTENTS);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());

      try {
         this.preparePartitioning();
         this.prepareCatalog();
         this.getRealm().getMeasures().getPhaseName().set(MiningPhase.CRAFTING_LOGMINER_CONTENTS);
         this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
         this.closeQueues(this.work);
         this.openQueues(this.work);
         this.work.getFuzzyRecordSink().initialize();
         this.resetCounters(this.work);
         LogVault.info((LogVault)LogVault.$fetch, (String)"Oracle CDC Origin fetch tracking: starting records fetching...: from scn {} to scn {}", (Object)Formatter.formatBigDecimal(this.work.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
         SelectLogMinerContent selectLogMinerContent = new SelectLogMinerContent(this.getRealm(), SessionScope.ROOT, this.work.getCurrentStartChange(), this.work.getCurrentStopChange());
         StatementResult resultLogMinerContent = selectLogMinerContent.query((logMinerContent) -> {
            if (this.getRealm().isInactive()) {
               throw new PipelineFinishedException();
            } else {
               this.work.getFetchRead().incrementAndGet();
               if (logMinerContent.getOperationCode() == 5) {
                  this.work.getFetchReadDDL().incrementAndGet();
               } else {
                  this.work.getFetchReadDDL().incrementAndGet();
               }

               if (LogVault.isTraceEnabled(LogVault.$rows)) {
                  LogVault.trace((LogVault)LogVault.$rows, (String)"Fetched row from LogMiner: {}", (Object)logMinerContent);
               }

               if (!DatabaseOperation.tracked(logMinerContent.getOperationCode(), this.getRealm().getConfiguration().data.trackLobs())) {
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_1137, new Object[]{logMinerContent});
               } else {
                  if (logMinerContent.getChange().equals(this.work.getCurrentStopChange().get())) {
                     this.craftLogMinerContentsSkipped(logMinerContent);
                  } else if (this.checkFuzzyLogMinerContent(logMinerContent, this.work.getLogMinerResultQueueDML().getLast())) {
                     this.craftLogMinerContentsOutOfOrder(logMinerContent);
                  } else {
                     this.craftLogMinerContentsRegular(logMinerContent);
                  }

                  if (LogVault.isDebugEnabled() && (this.work.getFetchRead().get() > 0 && this.work.getFetchRead().get() % 1000 == 0 || this.work.getFetchWritten().get() > 0 && this.work.getFetchWritten().get() % 1000 == 0)) {
                     LogVault.debug(LogVault.$fetch, "Oracle CDC fetch tracking: records fetched so far from scn {} to scn {} ... Read: {} rows - Read DDL: {} rows - Read DML: {} rows - Skipped: {} rows - Skipped DDL: {} rows - Skipped DML: {} rows - Out of Order: {} rows - Out of Order DDL: {} rows - Out of Order DML: {} rows - Written: {} rows - Written DDL: {} rows - Written DML: {} rows", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), this.work.getFetchRead().get(), this.work.getFetchReadDDL().get(), this.work.getFetchReadDML().get(), this.work.getFetchSkipped().get(), this.work.getFetchSkippedDDL().get(), this.work.getFetchSkippedDML().get(), this.work.getFetchOutOfOrder().get(), this.work.getFetchOutOfOrderDDL().get(), this.work.getFetchOutOfOrderDML().get(), this.work.getFetchWritten().get(), this.work.getFetchWrittenDDL().get(), this.work.getFetchWrittenDML().get());
                  }

                  this.heartBeat();
               }
            }
         });
         if (resultLogMinerContent != null) {
            resultLogMinerContent.close();
         }

         this.work.getFetchEnd().set(System.currentTimeMillis());
         LogVault.info(LogVault.$fetch, "Oracle CDC Origin fetch tracking: finished records fetching from scn {} to scn {}: Time: {} ms - Read: {} rows - Read DDL: {} rows - Read DML: {} rows - Skipped: {} rows - Skipped DDL: {} rows - Skipped DML: {} rows - Out of Order: {} rows - Out of Order DDL: {} rows - Out of Order DML: {} rows - ", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), this.work.getFetchEnd().get() - this.work.getFetchStart().get(), this.work.getFetchRead().get(), this.work.getFetchReadDDL().get(), this.work.getFetchReadDML().get(), this.work.getFetchSkipped().get(), this.work.getFetchSkippedDDL().get(), this.work.getFetchSkippedDML().get(), this.work.getFetchOutOfOrder().get(), this.work.getFetchOutOfOrderDDL().get(), this.work.getFetchOutOfOrderDML().get(), this.work.getFetchWritten().get(), this.work.getFetchWrittenDDL().get(), this.work.getFetchWrittenDML().get());
      } catch (PipelineFinishedException var3) {
         LogVault.info("Stopping result set ingestion as pipeline is in inactive state");
      } catch (StageException var4) {
         throw var4;
      } catch (JdbiException | SQLException | DatabaseException var5) {
         throw new RecoverableUncheckedException(var5);
      } catch (Throwable var6) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var6);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1026, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var6), var6});
      }

      return Optional.ofNullable(this.work);
   }

   public Optional craftLogMinerContentsSkipped(LogMinerContent logMinerContent) {
      if (LogVault.isDebugEnabled()) {
         LogVault.debug("Skipping LogMiner record as its change is equal to the stop change. It will be processed in the next ingestion. {} - {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), logMinerContent);
      }

      this.work.getFetchSkipped().incrementAndGet();
      if (logMinerContent.getOperationCode() == 5) {
         this.work.getFetchSkippedDDL().incrementAndGet();
      } else {
         this.work.getFetchSkippedDML().incrementAndGet();
      }

      return Optional.ofNullable(this.work);
   }

   public Optional craftLogMinerContentsOutOfOrder(LogMinerContent logMinerContent) {
      if (LogVault.isDebugEnabled()) {
         switch (this.getRealm().getFuzzyPolicy()) {
            case cache:
               LogVault.debug(OracleCDCOriginError.ORACLE_CDC_1162.getMessage(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), this.work.getLogMinerResultQueueDML().getLast(), logMinerContent);
            case label:
               LogVault.debug(OracleCDCOriginError.ORACLE_CDC_1190.getMessage(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), this.work.getLogMinerResultQueueDML().getLast(), logMinerContent);
         }
      }

      this.work.getFetchOutOfOrder().incrementAndGet();
      if (logMinerContent.getOperationCode() == 5) {
         this.work.getFetchOutOfOrderDDL().incrementAndGet();
      } else {
         this.work.getFetchOutOfOrderDML().incrementAndGet();
      }

      this.work.getFuzzyRecordSink().addOperation(logMinerContent, this.getRealm().getFuzzyPolicy());
      return Optional.ofNullable(this.work);
   }

   public Optional craftLogMinerContentsRegular(LogMinerContent logMinerContent) {
      if (LogVault.isDebugEnabled()) {
         LogVault.debug("Processing LogMiner record as its change is proper. {} - {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), logMinerContent);
      }

      this.work.getLogMinerResultQueueDML().setLast(logMinerContent);
      if (logMinerContent.getOperationCode() == 5) {
         try {
            this.work.getLogMinerResultQueueDDL().offer(logMinerContent);
         } catch (Exception var4) {
            throw new UnrecoverableUncheckedException(new StageException(OracleCDCOriginError.ORACLE_CDC_1146, new Object[]{var4}));
         }

         this.work.getFetchWritten().getAndIncrement();
         this.work.getFetchWrittenDDL().getAndIncrement();
      }

      try {
         this.work.getLogMinerResultQueueDML().offer(logMinerContent);
      } catch (Exception var3) {
         throw new UnrecoverableUncheckedException(new StageException(OracleCDCOriginError.ORACLE_CDC_1147, new Object[]{var3}));
      }

      this.work.getFetchWritten().getAndIncrement();
      this.work.getFetchWrittenDML().getAndIncrement();
      return Optional.ofNullable(this.work);
   }

   private void openQueues(LogMinerWork work) throws IOException {
      work.setLogMinerResultQueueDDL(this.getRealm().getConfiguration().tuning.fetchStrategy.openDictionaryQueue(work.getCurrentStartChange(), work.getCurrentStopChange(), this.getRealm().getConfiguration().tuning.fetchOverflow));
      work.setLogMinerResultQueueDML(this.getRealm().getConfiguration().tuning.fetchStrategy.openDataQueue(work.getCurrentStartChange(), work.getCurrentStopChange(), this.getRealm().getConfiguration().tuning.fetchOverflow));
      this.getRealm().setLogMinerResultQueueDDL(work.getLogMinerResultQueueDDL());
      this.getRealm().setLogMinerResultQueueDML(work.getLogMinerResultQueueDML());
   }

   private void closeQueues(LogMinerWork work) {
      try {
         if (work.getLogMinerResultQueueDDL() != null) {
            work.getLogMinerResultQueueDDL().close();
            work.setLogMinerResultQueueDDL(null);
            this.getRealm().setLogMinerResultQueueDDL(null);
         }
      } catch (Exception var4) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1144, new Object[]{var4});
      }

      try {
         if (work.getLogMinerResultQueueDML() != null) {
            work.getLogMinerResultQueueDML().close();
            work.setLogMinerResultQueueDML(null);
            this.getRealm().setLogMinerResultQueueDML(null);
         }

      } catch (Exception var3) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1145, new Object[]{var3});
      }
   }

   private void resetCounters(LogMinerWork work) {
      work.resetCounters();
   }

   public Optional checkLogMinerSession() throws RecoverableUncheckedException {
      List currentOnlineLogs = new ArrayList();

      try {
         SelectAllOnlineRedoLogs selectOnlineRedoLogs = new SelectAllOnlineRedoLogs(this.getRealm(), SessionScope.ROOT);
         Objects.requireNonNull(currentOnlineLogs);
         StatementResult resultAllOnlineRedoLogs = selectOnlineRedoLogs.query(currentOnlineLogs::add);
         if (resultAllOnlineRedoLogs != null) {
            resultAllOnlineRedoLogs.close();
         }
      } catch (StageException var7) {
         throw var7;
      } catch (JdbiException | SQLException | DatabaseException var8) {
         throw new RecoverableUncheckedException(var8);
      } catch (Throwable var9) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var9);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1126, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9), var9});
      }

      Iterator var10 = this.work.getAddedOnlineLogs().iterator();

      Optional actualOnlineLog;
      OnlineLog addedOnlineLog;
      do {
         if (!var10.hasNext()) {
            return Optional.empty();
         }

         addedOnlineLog = (OnlineLog)var10.next();
         actualOnlineLog = currentOnlineLogs.stream().filter((currentOnlineLog) -> {
            return currentOnlineLog.getLogThread().equals(addedOnlineLog.getLogThread()) && currentOnlineLog.getLogGroup().equals(addedOnlineLog.getLogGroup());
         }).findFirst();
         if (!actualOnlineLog.isPresent()) {
            throw new RecoverableUncheckedException(new StageException(OracleCDCOriginError.ORACLE_CDC_1127, new Object[0]));
         }
      } while(((OnlineLog)actualOnlineLog.get()).getLogSequence().equals(addedOnlineLog.getLogSequence()));

      LogVault.warn("Sequence number for online log {} has changed from {} to {}. Online log replaced by {}", addedOnlineLog.toString(), addedOnlineLog.getLogSequence(), ((OnlineLog)actualOnlineLog.get()).getLogSequence(), actualOnlineLog.toString());
      LogVault.warn((String)"Mining again last LogMiner window to ensure no data loss: {} to {}", (Object)Formatter.formatBigDecimal(this.work.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(this.work.getCurrentStopChange()));

      try {
         Thread.sleep(5000L);
      } catch (InterruptedException var6) {
         LogVault.warn("LogMiner mining was interrupted while checking the LogMiner session integrity...");
         Thread.currentThread().interrupt();
      }

      throw new SessionIntegrityException();
   }

   public Optional ingestLogMinerContents() throws MagicNumberSessionException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.INGESTING_LOGMINER_CONTENTS);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      LogMinerMark backupLandmark = this.backupSessionLogMinerMark();

      try {
         if (this.ingestLogMinerContentsDictionary()) {
            if (this.getRealm().getConfiguration().tuning.fetchStrategy == FetchValues.DIRECT) {
               LogVault.info("No need to craft LogMiner contents as mode DIRECT fetches them anyway");
            } else {
               LogVault.info("Crafting again LogMiner contents to pick changes from new discovered tables to track");
               this.craftLogMinerContents();
            }
         }
      } finally {
         this.restoreSessionLogMinerMark(backupLandmark);
      }

      if (this.getRealm().getDatabaseCatalog().getDictionary().isEmpty()) {
         LogVault.warn("Current schema/tables selection criteria matches no object. Skipping Data ingestion until mined tables available");
      } else {
         if (this.getRealm().getConfiguration().tuning.fetchStrategy == FetchValues.DIRECT) {
            this.fetchLogMinerContents();
         }

         this.ingestLogMinerContentsData();
      }

      this.checkFuzzyOperationIngestion();
      return Optional.ofNullable(this.work);
   }

   private LogMinerMark backupSessionLogMinerMark() {
      LogMinerMark backupLandmark = null;
      if (this.getSessionLogMinerMark() != null) {
         backupLandmark = new LogMinerMark(this.getSessionLogMinerMark().isAllowSame());
         backupLandmark.fromLogMinerMark(this.getSessionLogMinerMark());
      }

      return backupLandmark;
   }

   private void restoreSessionLogMinerMark(LogMinerMark backupLandmark) {
      if (backupLandmark == null) {
         this.setSessionLogMinerMark(null);
      } else {
         LogVault.debug((String)"Restoring current landmark form {} to {}", (Object)this.getSessionLogMinerMark(), (Object)backupLandmark);
         this.getSessionLogMinerMark().fromLogMinerMark(backupLandmark);
      }

   }

   public void fetchLogMinerContents() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.FETCHING_LOGMINER_CONTENTS);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());

      try {
         SelectLogMinerContent selectLogMinerContent = new SelectLogMinerContent(this.getRealm(), SessionScope.ROOT, this.work.getCurrentStartChange(), this.work.getCurrentStopChange());
         this.work.getLogMinerResultQueueDML().fetch(selectLogMinerContent.fetch());
      } catch (PipelineFinishedException var3) {
         LogVault.info("Stopping result set fetch as pipeline is in inactive state");
      } catch (StageException var4) {
         throw var4;
      } catch (JdbiException | SQLException | DatabaseException var5) {
         throw new RecoverableUncheckedException(var5);
      } catch (Throwable var6) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var6);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1026, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var6), var6});
      }

   }

   public boolean ingestLogMinerContentsDictionary() throws MagicNumberSessionException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.INGESTING_LOGMINER_CONTENTS_DICTIONARY);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());
      AtomicBoolean queueProcessed = new AtomicBoolean(false);
      AtomicBoolean first = new AtomicBoolean(true);
      AtomicReference lastOperation = new AtomicReference();
      this.work.setFuzzyRecordIterator(this.work.getFuzzyRecordSink().iterator());
      this.work.setLastFuzzyChangeSet(this.work.getFuzzyRecordIterator().hasNext() ? (Map.Entry)this.work.getFuzzyRecordIterator().next() : null);

      try {
         LogMinerContent logMinerContent;
         while((logMinerContent = this.work.getLogMinerResultQueueDDL().poll()) != null && this.getRealm().isActive()) {
            if (this.checkEdgeLogMinerContent(logMinerContent)) {
               this.ingestLogMinerContentsDictionarySkipped(logMinerContent);
            } else if (this.checkFuzzyLogMinerContent(logMinerContent, lastOperation)) {
               this.ingestLogMinerContentsDictionaryOutOfOrder(logMinerContent, queueProcessed, first, lastOperation);
            } else {
               this.arrangeLogMinerContentsDictionaryFuzzy(logMinerContent, queueProcessed, first, lastOperation);
               this.ingestLogMinerContentsDictionaryRegular(logMinerContent, queueProcessed, first, lastOperation);
            }
         }

         this.arrangeLogMinerContentsDictionaryFuzzy(RuntimeConstants.BIGGEST_LOGMINER_CONTENT, queueProcessed, first, lastOperation);
      } catch (MagicNumberSessionException var15) {
         throw var15;
      } catch (StageException var16) {
         throw var16;
      } catch (Throwable var17) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var17);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1128, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var17), var17});
      } finally {
         try {
            if (this.work.getLogMinerResultQueueDDL() != null) {
               this.work.getLogMinerResultQueueDDL().close();
               this.work.setLogMinerResultQueueDDL(null);
               this.getRealm().setLogMinerResultQueueDDL(null);
            }
         } catch (Exception var14) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1144, new Object[]{var14});
         }

      }

      return queueProcessed.get();
   }

   private void ingestLogMinerContentsDictionarySkipped(LogMinerContent logMinerContent) {
      if (LogVault.isDebugEnabled()) {
         LogVault.debug("Skipping LogMiner record as its change is equal to the stop change. It will be processed in the next ingestion. {} - {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), logMinerContent);
      }

   }

   private void ingestLogMinerContentsDictionaryOutOfOrder(LogMinerContent logMinerContent, AtomicBoolean queueProcessed, AtomicBoolean first, AtomicReference lastOperation) {
      switch (this.getRealm().getFuzzyPolicy()) {
         case cache:
            if (LogVault.isDebugEnabled()) {
               LogVault.debug(OracleCDCOriginError.ORACLE_CDC_1186.getMessage(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), lastOperation == null ? "<no last operation>" : lastOperation.get(), logMinerContent);
            }
         case label:
            if (LogVault.isDebugEnabled()) {
               LogVault.debug(OracleCDCOriginError.ORACLE_CDC_1191.getMessage(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), lastOperation == null ? "<no last operation>" : lastOperation.get(), logMinerContent);
            }

            logMinerContent.setFuzzy(true);
            this.ingestLogMinerContentsDictionaryRegular(logMinerContent, queueProcessed, first, null);
         default:
      }
   }

   private void arrangeLogMinerContentsDictionaryFuzzy(LogMinerContent logMinerContent, AtomicBoolean queueProcessed, AtomicBoolean first, AtomicReference lastOperation) {
      while(this.work.getLastFuzzyChangeSet() != null && ((BigDecimal)this.work.getLastFuzzyChangeSet().getKey()).compareTo(logMinerContent.getChange()) < 0) {
         if (LogVault.isDebugEnabled()) {
            LogVault.debug("Arranging dictionary operations for change < {} > based on content < {} >. With first flag < {} > and last operation < {} > in LogMiner window < {} - {} >", Formatter.formatBigDecimal((BigDecimal)this.work.getLastFuzzyChangeSet().getKey()), logMinerContent, first.get(), lastOperation == null ? "<no last operation>" : lastOperation.get(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
         }

         ((List)this.work.getLastFuzzyChangeSet().getValue()).forEach((fuzzyLogMinerRecord) -> {
            if (fuzzyLogMinerRecord.getContent().getOperationCode() == 5) {
               if (LogVault.isDebugEnabled()) {
                  LogVault.debug("Arranging dictionary operation {} for change < {} > based on content < {} >. With first flag < {} > and last operation < {} > in LogMiner window < {} - {} >", fuzzyLogMinerRecord, Formatter.formatBigDecimal((BigDecimal)this.work.getLastFuzzyChangeSet().getKey()), logMinerContent, first.get(), lastOperation == null ? "<no last operation>" : lastOperation.get(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
               }

               this.ingestLogMinerContentsDictionaryRegular(fuzzyLogMinerRecord.getContent(), queueProcessed, first, lastOperation);
               fuzzyLogMinerRecord.arrangedForDictionary();
            }

         });
         this.work.setLastFuzzyChangeSet(this.work.getFuzzyRecordIterator().hasNext() ? (Map.Entry)this.work.getFuzzyRecordIterator().next() : null);
      }

   }

   private void ingestLogMinerContentsDictionaryRegular(LogMinerContent logMinerContent, AtomicBoolean queueProcessed, AtomicBoolean first, AtomicReference lastOperation) {
      this.checkLeftOverOperations(logMinerContent, first);
      if (lastOperation != null) {
         lastOperation.set(logMinerContent);
      }

      if (LogVault.isTraceEnabled(LogVault.$rows)) {
         LogVault.trace((LogVault)LogVault.$rows, (String)"Browsed dictionary row from LogMiner: {}", (Object)logMinerContent);
      }

      this.checkMagicLogMinerContent(logMinerContent);
      this.heartBeat();
      if (this.logMinerContentGroup == null) {
         LogVault.trace(LogVault.$rows, "Created a new row group");
         this.logMinerContentGroup = new LogMinerContentGroup((BigDecimal)this.work.getCurrentStartChange().get(), (BigDecimal)this.work.getCurrentStopChange().get());
      } else {
         LogVault.trace(LogVault.$rows, "Grouping with previous row");
      }

      this.logMinerContentGroup.addRow(logMinerContent);
      if (logMinerContent.getContinuationSqlFlag().equals(ContinuationFlag.NO_MORE_ROWS.code)) {
         this.logMinerContentGroup.toRow(this.getRealm());
         if (LogVault.isTraceEnabled(LogVault.$offset)) {
            LogVault.trace(LogVault.$offset, "Processing dictionary record group: / {} / {} / {} / {} / {} / {} /", this.logMinerContentGroup.getRow().getChange(), this.logMinerContentGroup.getRow().getRecordSetId(), this.logMinerContentGroup.getRow().getSqlSequenceNumber(), this.logMinerContentGroup.getRow().getRowId(), this.logMinerContentGroup.getRow().getTransaction(), this.logMinerContentGroup.getRow().getOperation());
         }

         if (this.confirmIngestLogMinerContents()) {
            if (this.logMinerContentGroup.getRow().getOperationCode() != 5) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1132, new Object[]{this.logMinerContentGroup.toString()});
            }

            boolean recordProcessed = this.dictionaryMiner.mineDictionaryChange(this.logMinerContentGroup, DatabaseLanguage.DDL);
            queueProcessed.set(queueProcessed.get() || recordProcessed);
         }

         this.logMinerContentGroup = null;
      }

   }

   public boolean ingestLogMinerContentsData() throws MagicNumberSessionException {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.INGESTING_LOGMINER_CONTENTS_DATA);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());

      try {
         if (this.getSessionLogMinerMark() != null) {
            this.getSessionLogMinerMark().rewind();
         }

         if (this.getPendingLogMinerMark() != null) {
            this.getPendingLogMinerMark().rewind();
         }

         AtomicBoolean first = new AtomicBoolean(true);
         AtomicReference lastOperation = new AtomicReference();
         this.work.setFuzzyRecordIterator(this.work.getFuzzyRecordSink().iterator());
         this.work.setLastFuzzyChangeSet(this.work.getFuzzyRecordIterator().hasNext() ? (Map.Entry)this.work.getFuzzyRecordIterator().next() : null);

         LogMinerContent logMinerContent;
         while((logMinerContent = this.work.getLogMinerResultQueueDML().poll()) != null && this.getRealm().isActive()) {
            if (this.checkEdgeLogMinerContent(logMinerContent)) {
               this.ingestLogMinerContentsDataSkipped(logMinerContent);
            } else if (this.checkFuzzyLogMinerContent(logMinerContent, lastOperation)) {
               this.ingestLogMinerContentsDataOutOfOrder(logMinerContent, first, lastOperation);
            } else {
               this.arrangeLogMinerContentsDataFuzzy(logMinerContent, first, lastOperation);
               this.ingestLogMinerContentsDataRegular(logMinerContent, first, lastOperation);
            }
         }

         this.arrangeLogMinerContentsDataFuzzy(RuntimeConstants.BIGGEST_LOGMINER_CONTENT, first, lastOperation);
      } catch (MagicNumberSessionException var13) {
         throw var13;
      } catch (StageException var14) {
         throw var14;
      } catch (Throwable var15) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var15);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1133, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var15), var15});
      } finally {
         try {
            if (this.work.getLogMinerResultQueueDML() != null) {
               this.work.getLogMinerResultQueueDML().close();
               this.work.setLogMinerResultQueueDML(null);
               this.getRealm().setLogMinerResultQueueDML(null);
            }
         } catch (Exception var12) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1145, new Object[]{var12});
         }

      }

      return true;
   }

   private void ingestLogMinerContentsDataSkipped(LogMinerContent logMinerContent) {
      if (LogVault.isDebugEnabled()) {
         LogVault.debug("Skipping LogMiner record as its change is equal to the stop change. It will be processed in the next ingestion. {} - {} - {}", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), logMinerContent);
      }

   }

   private void ingestLogMinerContentsDataOutOfOrder(LogMinerContent logMinerContent, AtomicBoolean first, AtomicReference lastOperation) {
      switch (this.getRealm().getFuzzyPolicy()) {
         case cache:
            if (LogVault.isDebugEnabled()) {
               LogVault.debug(OracleCDCOriginError.ORACLE_CDC_1187.getMessage(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), lastOperation == null ? "<no last operation>" : lastOperation.get(), logMinerContent);
            }
         case label:
            if (LogVault.isDebugEnabled()) {
               LogVault.debug(OracleCDCOriginError.ORACLE_CDC_1192.getMessage(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), lastOperation == null ? "<no last operation>" : lastOperation.get(), logMinerContent);
            }

            logMinerContent.setFuzzy(true);
            this.ingestLogMinerContentsDataRegular(logMinerContent, first, null);
         default:
      }
   }

   private void arrangeLogMinerContentsDataFuzzy(LogMinerContent logMinerContent, AtomicBoolean first, AtomicReference lastOperation) {
      while(this.work.getLastFuzzyChangeSet() != null && ((BigDecimal)this.work.getLastFuzzyChangeSet().getKey()).compareTo(logMinerContent.getChange()) < 0) {
         if (LogVault.isDebugEnabled()) {
            LogVault.debug("Arranging data operations for change < {} > based on content < {} >. With first flag < {} > and last operation < {} > in LogMiner window < {} - {} >", Formatter.formatBigDecimal((BigDecimal)this.work.getLastFuzzyChangeSet().getKey()), logMinerContent, first.get(), lastOperation == null ? "<no last operation>" : lastOperation.get(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
         }

         ((List)this.work.getLastFuzzyChangeSet().getValue()).forEach((fuzzyLogMinerRecord) -> {
            if (LogVault.isDebugEnabled()) {
               LogVault.debug("Arranging data operation {} for change < {} > based on content < {} >. With first flag < {} > and last operation < {} > in LogMiner window < {} - {} >", fuzzyLogMinerRecord, Formatter.formatBigDecimal((BigDecimal)this.work.getLastFuzzyChangeSet().getKey()), logMinerContent, first.get(), lastOperation == null ? "<no last operation>" : lastOperation.get(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
            }

            this.ingestLogMinerContentsDataRegular(fuzzyLogMinerRecord.getContent(), first, lastOperation);
            fuzzyLogMinerRecord.arrangedForData();
         });
         this.work.setLastFuzzyChangeSet(this.work.getFuzzyRecordIterator().hasNext() ? (Map.Entry)this.work.getFuzzyRecordIterator().next() : null);
      }

   }

   private void ingestLogMinerContentsDataRegular(LogMinerContent logMinerContent, AtomicBoolean first, AtomicReference lastOperation) {
      this.checkLeftOverOperations(logMinerContent, first);
      if (lastOperation != null) {
         lastOperation.set(logMinerContent);
      }

      if (LogVault.isTraceEnabled(LogVault.$rows)) {
         LogVault.trace((LogVault)LogVault.$rows, (String)"Browsed data row from LogMiner: {}", (Object)logMinerContent);
      }

      this.checkMagicLogMinerContent(logMinerContent);
      this.heartBeat();
      this.getDataHandler().getRecordDatabase().set(logMinerContent);
      this.getDataHandler().getRecordDatabaseInstant().set(logMinerContent.getTimestamp());
      this.getDataHandler().getRecordServerInstant().set(LocalDateTime.now());
      this.getRealm().getMeasures().getLatencyServerCurrentChange().set(logMinerContent.getChange());
      this.getRealm().getMeasures().getLatencyServerCurrentInstant().set(logMinerContent.getTimestamp());
      if (!DatabaseOperation.tracked(logMinerContent.getOperationCode(), this.getRealm().getConfiguration().data.trackLobs())) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1137, new Object[]{logMinerContent});
      } else {
         if (this.logMinerContentGroup == null) {
            LogVault.trace(LogVault.$rows, "Created a new row group");
            this.logMinerContentGroup = new LogMinerContentGroup((BigDecimal)this.work.getCurrentStartChange().get(), (BigDecimal)this.work.getCurrentStopChange().get());
         } else {
            LogVault.trace(LogVault.$rows, "Grouping with previous row");
         }

         this.logMinerContentGroup.addRow(logMinerContent);
         if (logMinerContent.getContinuationSqlFlag().equals(ContinuationFlag.NO_MORE_ROWS.code)) {
            this.logMinerContentGroup.toRow(this.getRealm());
            if (LogVault.isTraceEnabled(LogVault.$offset)) {
               LogVault.trace(LogVault.$offset, "Processing data record group: / {} / {} / {} / {} / {} / {} /", this.logMinerContentGroup.getRow().getChange(), this.logMinerContentGroup.getRow().getRecordSetId(), this.logMinerContentGroup.getRow().getSqlSequenceNumber(), this.logMinerContentGroup.getRow().getRowId(), this.logMinerContentGroup.getRow().getTransaction(), this.logMinerContentGroup.getRow().getOperation());
               LogVault.trace((LogVault)LogVault.$offset, (String)"- Session Mark: {} - {}", (Object)(this.getSessionLogMinerMark() == null ? "<null>" : this.getSessionLogMinerMark().hashCode()), (Object)this.getSessionLogMinerMark());
               LogVault.trace((LogVault)LogVault.$offset, (String)"- Pending Mark: {} - {}", (Object)(this.getPendingLogMinerMark() == null ? "<null>" : this.getPendingLogMinerMark().hashCode()), (Object)this.getPendingLogMinerMark());
               LogVault.trace((LogVault)LogVault.$offset, (String)"- Current Mark: {} - {}", (Object)(this.getCurrentLogMinerMark() == null ? "<null>" : this.getCurrentLogMinerMark().hashCode()), (Object)this.getCurrentLogMinerMark());
            }

            if (this.confirmIngestLogMinerContents()) {
               if (LogVault.isTraceEnabled(LogVault.$rows)) {
                  LogVault.trace(LogVault.$rows, "Accepting record group: / {} / {} / {} / {} / {} / {} /", this.logMinerContentGroup.getRow().getChange(), this.logMinerContentGroup.getRow().getRecordSetId(), this.logMinerContentGroup.getRow().getSqlSequenceNumber(), this.logMinerContentGroup.getRow().getRowId(), this.logMinerContentGroup.getRow().getTransaction(), this.logMinerContentGroup.getRow().getOperation());
                  LogVault.trace((LogVault)LogVault.$rows, (String)"Sending record to reader ring buffer: {}", (Object)this.logMinerContentGroup.getRow());
               }

               this.getRealm().getMeasures().getDelverRecordsInput().incrementAndGet();
               ReaderMessageLogMiner message = new ReaderMessageLogMiner();
               message.setSignal(this.getDataHandler().getSignal().getAndIncrement());
               message.setIngested(this.logMinerContentGroup.getIngested());
               message.setData(new LogMinerRecord(this.logMinerContentGroup.getTable(), this.logMinerContentGroup.getRow()));
               if (LogVault.isTraceEnabled(LogVault.$rows)) {
                  LogVault.trace((LogVault)LogVault.$rows, (String)"Sending message to reader ring buffer: {}", (Object)message.getData());
               }

               boolean publish = false;
               if (logMinerContent.isFuzzy()) {
                  publish = true;
               } else if (this.work.getLogMinerChangeSlot().getChange().get() == null) {
                  this.work.getLogMinerChangeSlot().initialize(this.getRealm(), this.work, logMinerContent.getChange());
                  this.work.getLogMinerChangeSlot().cache(logMinerContent);
                  publish = true;
               } else {
                  int timeline = logMinerContent.getChange().compareTo((BigDecimal)this.work.getLogMinerChangeSlot().getChange().get());
                  if (timeline < 0) {
                     publish = false;
                     if (LogVault.isDebugEnabled(LogVault.$rows)) {
                        LogVault.trace((LogVault)LogVault.$rows, (String)"Discarding operation as it is previous to last forwarded to reader ring buffer: {}", (Object)message.getData());
                     }
                  } else if (timeline == 0) {
                     LogMinerRowSignature signature = new LogMinerRowSignature(logMinerContent);
                     if (this.work.getLogMinerChangeSlot().contains(signature)) {
                        publish = false;
                        if (LogVault.isDebugEnabled(LogVault.$rows)) {
                           LogVault.trace((LogVault)LogVault.$rows, (String)"Discarding operation as it is already cached and forwarded to reader ring buffer: {}", (Object)message.getData());
                        }
                     } else {
                        publish = true;
                        this.work.getLogMinerChangeSlot().cache(signature);
                     }
                  } else {
                     publish = true;
                     this.work.getLogMinerChangeSlot().initialize(this.getRealm(), this.work, logMinerContent.getChange());
                     this.work.getLogMinerChangeSlot().cache(logMinerContent);
                  }
               }

               if (publish) {
                  if (message.getData().getRow().getRowId().equals("AAAAAAAAAAAAAAAAAA") && DatabaseOperation.cud(message.getData().getRow().getOperationCode())) {
                     if (this.logMinerContentGroupMessage != null) {
                        if (!this.getRealm().ignoreMissingRowIdIssue()) {
                           throw new StageException(OracleCDCOriginError.ORACLE_CDC_1172, new Object[]{this.logMinerContentGroupMessage.toString(), this.logMinerContentGroup.toString()});
                        }

                        this.logMinerContentGroupMessage.getData().qualify();
                        this.getEventHandler().getTargetQueue().publishEvent(this.getEventHandler(), this.logMinerContentGroupMessage);
                        this.getRealm().getMeasures().getDelverRecordsOutput().incrementAndGet();
                     }

                     this.logMinerContentGroupMessage = message;
                  } else {
                     boolean adjustLogMinerContentGroupMessage = true;
                     if (this.logMinerContentGroupMessage != null) {
                        if (!this.logMinerContentGroupMessage.getData().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE) || !this.logMinerContentGroup.getRow().getSequence().equals(OracleConstants.SECOND_SEQUENCE)) {
                           if (!this.getRealm().ignoreMissingRowIdIssue()) {
                              throw new StageException(OracleCDCOriginError.ORACLE_CDC_1173, new Object[]{this.logMinerContentGroupMessage.toString(), this.logMinerContentGroup.toString()});
                           }

                           adjustLogMinerContentGroupMessage = false;
                        }

                        if (!this.logMinerContentGroupMessage.getData().getRow().getTransaction().equals(this.logMinerContentGroup.getRow().getTransaction()) || !this.logMinerContentGroupMessage.getData().getRow().getTableName().equals(this.logMinerContentGroup.getRow().getTableName())) {
                           if (!this.getRealm().ignoreMissingRowIdIssue()) {
                              throw new StageException(OracleCDCOriginError.ORACLE_CDC_1185, new Object[]{this.logMinerContentGroupMessage.toString(), this.logMinerContentGroup.toString()});
                           }

                           adjustLogMinerContentGroupMessage = false;
                        }

                        if (adjustLogMinerContentGroupMessage) {
                           this.logMinerContentGroupMessage.getData().getRow().setRowId(this.logMinerContentGroup.getRow().getRowId());
                        }

                        this.logMinerContentGroupMessage.getData().qualify();
                        this.getEventHandler().getTargetQueue().publishEvent(this.getEventHandler(), this.logMinerContentGroupMessage);
                        this.getRealm().getMeasures().getDelverRecordsOutput().incrementAndGet();
                        this.logMinerContentGroupMessage = null;
                     }

                     this.getEventHandler().getTargetQueue().publishEvent(this.getEventHandler(), message);
                     this.getRealm().getMeasures().getDelverRecordsOutput().incrementAndGet();
                  }
               }
            }

            this.logMinerContentGroup = null;
         }

      }
   }

   private boolean checkFuzzyLogMinerContent(LogMinerContent logMinerContent, AtomicReference lastOperation) {
      return this.checkFuzzyLogMinerContent(logMinerContent, (LogMinerContent)lastOperation.get());
   }

   private boolean checkFuzzyLogMinerContent(LogMinerContent logMinerContent, LogMinerContent lastOperation) {
      return lastOperation != null && logMinerContent.getChange().compareTo(lastOperation.getChange()) < 0;
   }

   private boolean checkEdgeLogMinerContent(LogMinerContent logMinerContent) {
      return logMinerContent.getChange().equals(this.work.getCurrentStopChange().get());
   }

   private void checkLeftOverOperations(LogMinerContent logMinerContent, AtomicBoolean first) {
      if (first.get()) {
         if (this.logMinerContentGroupMessage != null) {
            if (!this.getRealm().ignoreMissingRowIdIssue()) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1171, new Object[]{this.logMinerContentGroupMessage.toString(), this.logMinerContentGroup.toString()});
            }

            this.logMinerContentGroupMessage.getData().qualify();
            this.getEventHandler().getTargetQueue().publishEvent(this.getEventHandler(), this.logMinerContentGroupMessage);
            this.getRealm().getMeasures().getDelverRecordsOutput().incrementAndGet();
         }

         if (this.logMinerContentGroup != null) {
            if (!this.getRealm().smartLeftOverOperationIssueHandling()) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1027, new Object[]{this.logMinerContentGroup.getStartChange().toPlainString(), this.logMinerContentGroup.getStopChange().toPlainString(), ((BigDecimal)this.work.getCurrentStartChange().get()).toPlainString(), ((BigDecimal)this.work.getCurrentStopChange().get()).toPlainString(), this.logMinerContentGroup.toString(), logMinerContent.toString()});
            }

            if (this.logMinerContentGroup.getRows().size() > 0) {
               if (((LogMinerContent)this.logMinerContentGroup.getRows().get(0)).getChange().compareTo((BigDecimal)this.work.getCurrentStartChange().get()) < 0) {
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_1027, new Object[]{this.logMinerContentGroup.getStartChange().toPlainString(), this.logMinerContentGroup.getStopChange().toPlainString(), ((BigDecimal)this.work.getCurrentStartChange().get()).toPlainString(), ((BigDecimal)this.work.getCurrentStopChange().get()).toPlainString(), this.logMinerContentGroup.toString(), logMinerContent.toString()});
               }

               if (LogVault.isTraceEnabled()) {
                  LogVault.trace("Discarding multi-row operation left over as it will be ingested again: {} - {} :: {} - {} :: {} - {}", this.logMinerContentGroup.getStartChange().toPlainString(), this.logMinerContentGroup.getStopChange().toPlainString(), ((BigDecimal)this.work.getCurrentStartChange().get()).toPlainString(), ((BigDecimal)this.work.getCurrentStopChange().get()).toPlainString(), this.logMinerContentGroup.toString(), logMinerContent.toString());
               }

               this.logMinerContentGroup = null;
            } else {
               if (LogVault.isTraceEnabled()) {
                  LogVault.trace("Discarding empty multi-row operation left over as it will be ingested again: {} - {} :: {} - {} :: {} - {}", this.logMinerContentGroup.getStartChange().toPlainString(), this.logMinerContentGroup.getStopChange().toPlainString(), ((BigDecimal)this.work.getCurrentStartChange().get()).toPlainString(), ((BigDecimal)this.work.getCurrentStopChange().get()).toPlainString(), this.logMinerContentGroup.toString(), logMinerContent.toString());
               }

               this.logMinerContentGroup = null;
            }
         }

         first.set(false);
      }

   }

   private void checkMagicLogMinerContent(LogMinerContent logMinerContent) throws MagicNumberSessionException {
      if (logMinerContent.isMagic()) {
         if (this.work.getMagicLogMinerContentRetries().get() < this.getRealm().getConfiguration().resilience.orphanOperationsScanRetries) {
            this.work.getMagicLogMinerContentRetries().incrementAndGet();
            LogVault.warn("Found orphan LogMiner content. Restarting current LogMiner window. {} - {} - {} - {}", this.work.getMagicLogMinerContentRetries().get(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), logMinerContent.toString());
            if (this.getRealm().getConfiguration().resilience.orphanOperationsEventScanInterval > 0) {
               try {
                  Thread.sleep((long)this.getRealm().getConfiguration().resilience.orphanOperationsEventScanInterval);
               } catch (InterruptedException var3) {
                  LogVault.warn("LogMiner mining was interrupted while checking the LogMiner non-standard status...");
                  Thread.currentThread().interrupt();
               }

               throw new MagicNumberSessionException();
            }
         } else {
            this.work.getMagicLogMinerContentRows().incrementAndGet();
            LogVault.warn("Found orphan LogMiner content. Processing it anyway. {} - {} - {} - {}", this.work.getMagicLogMinerContentRows().get(), Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), logMinerContent.toString());
         }
      }

   }

   private void checkFuzzyOperationIngestion() throws MagicNumberSessionException {
      if (LogVault.isTraceEnabled()) {
         LogVault.trace((String)"Checking fuzzy records sink consistency in LogMiner window < {} - {} >", (Object)Formatter.formatBigDecimal(this.work.getCurrentStartChange()), (Object)Formatter.formatBigDecimal(this.work.getCurrentStopChange()));
      }

      this.work.getFuzzyRecordSink().iterator().forEachRemaining((fuzzyLogMinerChangeSet) -> {
         if (LogVault.isTraceEnabled()) {
            LogVault.trace("Checking fuzzy records changeset consistency in LogMiner window < {} - {} > and change < {} >", Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), Formatter.formatBigDecimal((BigDecimal)fuzzyLogMinerChangeSet.getKey()));
         }

         ((List)fuzzyLogMinerChangeSet.getValue()).forEach((fuzzyLogMinerRecord) -> {
            if (fuzzyLogMinerRecord.getContent().getOperationCode() != 5 || fuzzyLogMinerRecord.isArrangedForDictionary() && fuzzyLogMinerRecord.isArrangedForData()) {
               if (fuzzyLogMinerRecord.getContent().getOperationCode() != 5 && (fuzzyLogMinerRecord.isArrangedForDictionary() || !fuzzyLogMinerRecord.isArrangedForData())) {
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_1189, new Object[]{Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), fuzzyLogMinerRecord});
               }
            } else {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1188, new Object[]{Formatter.formatBigDecimal(this.work.getCurrentStartChange()), Formatter.formatBigDecimal(this.work.getCurrentStopChange()), fuzzyLogMinerRecord});
            }
         });
      });
   }

   private boolean confirmIngestLogMinerContents() {
      return this.logMinerContentGroup.getRow().isFuzzy() || this.confirmIngestLogMinerContentsMark();
   }

   private boolean confirmIngestLogMinerContentsMark() {
      boolean keepRecord = true;
      if (keepRecord && this.getSessionLogMinerMark() != null && this.getSessionLogMinerMark().after(this.logMinerContentGroup.getRow().getChange(), this.logMinerContentGroup.getRow().getRecordSetId(), this.logMinerContentGroup.getRow().getSqlSequenceNumber(), this.logMinerContentGroup.getRow().getRowId())) {
         LogVault.info((String)"Omitting record {} as it is before the current mark: {}", (Object)this.logMinerContentGroup, (Object)this.getSessionLogMinerMark());
         keepRecord = false;
      }

      if (keepRecord && this.getSessionLogMinerMark() == null) {
         this.setSessionLogMinerMark(new LogMinerMark(false));
         this.getSessionLogMinerMark().set(this.logMinerContentGroup.getRow().getTimestamp(), this.logMinerContentGroup.getRow().getChange(), this.logMinerContentGroup.getRow().getRecordSetId(), this.logMinerContentGroup.getRow().getSqlSequenceNumber(), this.logMinerContentGroup.getRow().getRowId());
      }

      if (keepRecord && this.getPendingLogMinerMark() != null && this.getPendingLogMinerMark().after(this.logMinerContentGroup.getRow().getChange(), this.logMinerContentGroup.getRow().getRecordSetId(), this.logMinerContentGroup.getRow().getSqlSequenceNumber(), this.logMinerContentGroup.getRow().getRowId())) {
         LogVault.info((String)"Omitting record {} as it is before the pending offset mark: {}", (Object)this.logMinerContentGroup, (Object)this.getPendingLogMinerMark());
         keepRecord = false;
      }

      return keepRecord;
   }

   public Optional endLogMinerSession() {
      this.getRealm().getMeasures().getPhaseName().set(MiningPhase.ENDING_LOGMINER_SESSION);
      this.getRealm().getMeasures().getPhaseStart().set(LocalDateTime.now());

      try {
         (new CallLogMinerEnd(this.getRealm(), SessionScope.ROOT)).call();
      } catch (StageException var4) {
         throw var4;
      } catch (SQLException | JdbiException var5) {
         int oracleErrorNumber = OracleErrorResolver.getOracleErrorNumber((Throwable)var5);
         if (oracleErrorNumber != OracleError.NONE.getNumber() && oracleErrorNumber != OracleError.ORA_01307.getNumber()) {
            throw new RecoverableUncheckedException(var5);
         }
      } catch (Throwable var6) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var6);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1023, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var6), var6});
      }

      if (this.getRealm().isActive() && this.getRealm().isProducing() && this.getRealm().getConfiguration().resilience.waitTimeAfterEnd > 0) {
         try {
            Thread.sleep((long)this.getRealm().getConfiguration().resilience.waitTimeAfterEnd);
         } catch (InterruptedException var3) {
            LogVault.warn("LogMiner mining was interrupted while ending a new LogMiner session...");
            Thread.currentThread().interrupt();
         }
      }

      return Optional.ofNullable(this.work);
   }

   public Optional resetLogMinerWork() {
      this.work.reset();
      return Optional.ofNullable(this.work);
   }

   public OracleCDCEventHandler getEventHandler() {
      return this.eventHandler;
   }

   private LogMinerHandler getDataHandler() {
      return this.dataHandler;
   }

   private LogMinerMark getSessionLogMinerMark() {
      return this.dataHandler.getLogMinerBase().getSessionLogMinerMark();
   }

   private void setSessionLogMinerMark(LogMinerMark mark) {
      this.dataHandler.getLogMinerBase().setSessionLogMinerMark(mark);
   }

   private LogMinerMark getPendingLogMinerMark() {
      return this.dataHandler.getLogMinerBase().getPendingLogMinerMark();
   }

   private void setPendingLogMinerMark(LogMinerMark mark) {
      this.dataHandler.getLogMinerBase().setPendingLogMinerMark(mark);
   }

   private LogMinerMark getCurrentLogMinerMark() {
      return this.dataHandler.getLogMinerBase().getCurrentLogMinerMark();
   }

   private void setCurrentLogMinerMark(LogMinerMark mark) {
      this.dataHandler.getLogMinerBase().setCurrentLogMinerMark(mark);
   }

   // $FF: synthetic method
   private static Object $deserializeLambda$(SerializedLambda lambda) {
      switch (lambda.getImplMethodName()) {
         case "lambda$prospect$87d70b04$1":
            if (lambda.getImplMethodKind() == 7 && lambda.getFunctionalInterfaceClass().equals("io/vavr/CheckedFunction0") && lambda.getFunctionalInterfaceMethodName().equals("apply") && lambda.getFunctionalInterfaceMethodSignature().equals("()Ljava/lang/Object;") && lambda.getImplClass().equals("com/streamsets/pipeline/stage/origin/jdbc/cdc/handler/logminer/miner/LogMiner") && lambda.getImplMethodSignature().equals("()Ljava/util/Optional;")) {
               return () -> {
                  Stream prospectChain = Stream.of(this::endLogMinerSession, this::assembleLogList, this::checkLogList, this::setupLogMinerSession, this::startLogMinerSession, this::describeLogMinerSession, this::craftLogMinerContents, this::checkLogMinerSession, this::ingestLogMinerContents, this::endLogMinerSession, this::resetLogMinerWork);
                  AtomicBoolean notified = new AtomicBoolean(false);
                  prospectChain.forEach((supplier) -> {
                     if (this.getRealm().isActive() && this.getRealm().isProducing() && !this.work.getAborted().get()) {
                        Optional var3 = (Optional)supplier.get();
                     } else if (!notified.get()) {
                        notified.set(true);
                        LogVault.info(LogVault.$redolog, "Pipeline has been stopped. Cancelling LogMiner contents extraction chain...:");
                     }

                  });
                  return Optional.ofNullable(this.work);
               };
            }
         default:
            throw new IllegalArgumentException("Invalid lambda deserialization");
      }
   }
}
