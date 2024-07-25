package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DatabaseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.time.BatchAlarm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.handler.logminer.LogMinerHandlerConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.function.OracleSystemValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginSetting;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.EvictedTransactionValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.StartModeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.BatchContextWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.ClusteredRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Complex;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerBase;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Operation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.OperationOutcome;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.RecordDescriptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Transaction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.DatabaseState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.DataHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.InterpreterWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.MinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.composer.RecordComposer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.interpreter.OperationVisitor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.DictionaryMiner;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.DictionaryMinerLarge;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.LogMiner;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.LogMinerWallet;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.publisher.EventPublisher;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.transaction.TransactionBroker;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.LogMinerBatchContextWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.assembler.LobRecordAssembler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.assembler.RecordAssembler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.assembler.SimpleAssembler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DelverTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.EventType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MergerTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleSpecialCharacterSet;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.threading.ThreadUncaughtExceptionHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.delver.DelverEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerMessageLogMiner;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderMessageLogMiner;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessageLogMiner;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.lang3.StringUtils;

public abstract class LogMinerHandler extends DataHandler {
   private ThreadFactory delverThreadFactory;
   private ExecutorService delverExecutor;
   private ThreadFactory mergerThreadFactory;
   private ExecutorService mergerExecutor;
   private TransactionBroker transactionBroker;
   private OperationVisitor operationVisitor;
   private RecordComposer recordComposer;
   private EventPublisher eventPublisher;
   private RecordAssembler assembler;
   private final AtomicReference currentDatabaseIncarnation;
   private AtomicReference currentDatabaseInstant;
   private AtomicReference currentDatabaseChange;
   private final BatchAlarm batchAlarm;
   private final LogMinerBase logMinerBase;
   private final List clusteredRecordList;
   private ClusteredRecord clusteredRecordLast;

   public LogMinerHandler(OracleCDCOriginRealm realm) {
      super(realm);
      this.currentDatabaseIncarnation = new AtomicReference(BigDecimal.valueOf(LogMinerHandlerConstants.NO_INCARNATION.longValue()));
      this.currentDatabaseInstant = new AtomicReference(LocalDateTime.MIN);
      this.currentDatabaseChange = new AtomicReference(BigDecimal.valueOf(LogMinerHandlerConstants.NO_CHANGE.longValue()));
      this.clusteredRecordList = new ArrayList();
      this.clusteredRecordLast = null;
      this.batchAlarm = new BatchAlarm(realm);
      this.logMinerBase = new LogMinerBase();
      this.assembler = (RecordAssembler)(this.getRealm().getConfiguration().data.trackLobs() ? new LobRecordAssembler(this.getRealm(), this.getSignal()) : new SimpleAssembler());
   }

   public void setup() {
      this.setupDelverThreadFactory();
      this.setupDelverExecutor();
      this.setupMergerThreadFactory();
      this.setupMergerExecutor();
   }

   public void prepare() {
      this.setupTransactionBroker();
      this.setupOperationVisitor();
      this.setupRecordComposer();
      this.setupEventPublisher();
   }

   public List init() {
      List issues = new ArrayList();

      try {
         if (this.getRealm() != null && this.getRealm().isActive()) {
            this.getRealm().getDatabaseRootRepository().getSession();
         } else {
            LogVault.info("Skipping root repository session setup as pipeline is stopping");
         }
      } catch (DatabaseException var11) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0010, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var11)}));
      } catch (StageError var12) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), var12.getErrorCode(), var12.getParameters()));
      }

      try {
         if (this.getRealm() != null && this.getRealm().isActive()) {
            this.getRealm().getDatabaseOwnerRepository().getSession();
         } else {
            LogVault.info("Skipping owner repository session setup as pipeline is stopping");
         }
      } catch (DatabaseException var9) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0011, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var9)}));
      } catch (StageError var10) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), var10.getErrorCode(), var10.getParameters()));
      }

      try {
         if (this.getRealm() != null && this.getRealm().isActive()) {
            this.getRealm().getDatabaseMonitorRepository().getSession();
         } else {
            LogVault.info("Skipping monitor repository session setup as pipeline is stopping");
         }
      } catch (DatabaseException var7) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0075, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var7)}));
      } catch (StageError var8) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), var8.getErrorCode(), var8.getParameters()));
      }

      if (this.getRealm() != null && this.getRealm().isActive()) {
         TimeZone timeZone = this.getCurrentDatabaseTimeZone(issues);
         if (timeZone != null) {
            this.getCurrentDatabaseTimeZone().set(timeZone);
         }
      } else {
         LogVault.info("Skipping database timezone retrieval as pipeline is stopping");
      }

      if (this.getRealm() != null && this.getRealm().isActive()) {
         DatabaseState databaseState = this.getCurrentDatabaseState(issues);
         if (databaseState != null) {
            this.getCurrentDatabaseOracleCharacterSet().set(databaseState.getCharacterSet());
            this.getCurrentDatabaseOracleNationalCharacterSet().set(databaseState.getNationalCharacterSet());
            Charset charset = OracleSpecialCharacterSet.javaCharacterSet(databaseState.getCharacterSet());
            if (charset != null) {
               this.getCurrentDatabaseJavaCharacterSet().set(charset);
            } else {
               issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0071, new Object[]{databaseState.getCharacterSet()}));
            }

            charset = OracleSpecialCharacterSet.javaCharacterSet(databaseState.getNationalCharacterSet());
            if (charset != null) {
               this.getCurrentDatabaseJavaNationalCharacterSet().set(charset);
            } else {
               issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0072, new Object[]{databaseState.getNationalCharacterSet()}));
            }
         }
      } else {
         LogVault.info("Skipping database character sets retrieval as pipeline is stopping");
      }

      if (this.getRealm() != null && this.getRealm().isActive()) {
         BigDecimal incarnation = this.getCurrentDatabaseIncarnation(issues);
         if (incarnation != null) {
            this.getCurrentDatabaseIncarnation().set(incarnation);
         }
      } else {
         LogVault.info("Skipping database incarnation retrieval as pipeline is stopping");
      }

      LocalDateTime databaseInstant = null;
      if (this.getRealm() != null && this.getRealm().isActive()) {
         databaseInstant = this.getCurrentDatabaseInstant(issues);
         if (databaseInstant != null) {
            this.getCurrentDatabaseInstant().set(databaseInstant);
         }
      } else {
         LogVault.info("Skipping database current instant retrieval as pipeline is stopping");
      }

      BigDecimal databaseChange = null;
      if (this.getRealm() != null && this.getRealm().isActive()) {
         databaseChange = this.getCurrentDatabaseSystemChange(issues);
         if (databaseChange != null) {
            this.getCurrentDatabaseChange().set(databaseChange);
         }
      } else {
         LogVault.info("Skipping database current system change number retrieval as pipeline is stopping");
      }

      if (this.getRealm().getConfiguration().oracle.startMode == StartModeValues.CHANGE) {
         if (this.getRealm() != null && this.getRealm().isActive()) {
            BigDecimal initialChange = BigDecimal.valueOf(this.getRealm().getConfiguration().oracle.initialChange);
            if (!((BigDecimal)this.getCurrentDatabaseChange().get()).equals(LogMinerHandlerConstants.NO_CHANGE) && initialChange.compareTo(databaseChange) > 0) {
               issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.INITIAL_CHANGE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0006, new Object[]{databaseChange.toPlainString(), this.getRealm().getConfiguration().oracle.initialChange}));
            }
         } else {
            LogVault.info("Skipping start point check (change) as pipeline is stopping");
         }
      }

      if (this.getRealm().getConfiguration().oracle.startMode == StartModeValues.INSTANT) {
         if (this.getRealm() != null && this.getRealm().isActive()) {
            try {
               DateTimeFormatter formatter = (new DateTimeFormatterBuilder()).parseLenient().appendPattern("yyyy-MM-dd HH:mm:ss").toFormatter();
               LocalDateTime initialInstant = LocalDateTime.parse(this.getRealm().getConfiguration().oracle.initialInstant, formatter);
               if (!((LocalDateTime)this.getCurrentDatabaseInstant().get()).equals(LogMinerHandlerConstants.NO_INSTANT) && initialInstant.isAfter(databaseInstant)) {
                  issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.INITIAL_CHANGE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0007, new Object[]{databaseInstant, this.getRealm().getConfiguration().oracle.initialInstant}));
               }
            } catch (DateTimeParseException var6) {
               issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.INITIAL_CHANGE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0008, new Object[0]));
            }
         } else {
            LogVault.info("Skipping start point check (instant) as pipeline is stopping");
         }
      }

      return issues;
   }

   public Map offsetParameters() {
      return new HashMap();
   }

   public void teardown() {
      if (this.operationVisitor != null) {
         try {
            LogVault.info("(teardown) - Shutting down Operation Visitor Handler");
            this.operationVisitor.shutdown();
         } catch (Throwable var4) {
            LogVault.info("(teardown) - Failed to shutdown Operation Visitor Handler", var4);
         }
      }

      if (this.delverExecutor != null) {
         try {
            LogVault.info("(teardown) - Shutting down Delver Executor Handler");
            this.delverExecutor.shutdownNow();
         } catch (Throwable var3) {
            LogVault.info("(teardown) - Failed to shutdown Delver Executor Handler", var3);
         }
      }

      if (this.mergerExecutor != null) {
         try {
            LogVault.info("(teardown) - Shutting down Merger Executor Handler");
            this.mergerExecutor.shutdownNow();
         } catch (Throwable var2) {
            LogVault.info("(teardown) - Failed to shutdown Merger Executor Handler", var2);
         }
      }

   }

   private void setupDelverThreadFactory() {
      this.delverThreadFactory = (new ThreadFactoryBuilder()).setNameFormat(this.setupDelverWorkerThreadName(DelverTask.MINE)).setDaemon(true).setUncaughtExceptionHandler(new ThreadUncaughtExceptionHandler(this.getRealm())).build();
   }

   private String setupDelverWorkerThreadName(DelverTask delverTask) {
      return MessageFormat.format("{0} - <Oracle CDC Origin Delver>::<{1}>::{2}::<%d>", Thread.currentThread().getName(), this.getRealm().getInstance(), delverTask.getLabel());
   }

   private void setupDelverExecutor() {
      this.delverExecutor = Executors.newCachedThreadPool(this.getDelverThreadFactory());
   }

   private void setupMergerThreadFactory() {
      this.mergerThreadFactory = (new ThreadFactoryBuilder()).setNameFormat(this.setupMergerWorkerThreadName(MergerTask.INTERPRET)).setDaemon(true).setUncaughtExceptionHandler(new ThreadUncaughtExceptionHandler(this.getRealm())).build();
   }

   private String setupMergerWorkerThreadName(MergerTask mergerTask) {
      return MessageFormat.format("{0} - <Oracle CDC Origin Merger>::<{1}>::{2}::<%d>", Thread.currentThread().getName(), this.getRealm().getInstance(), mergerTask.getLabel());
   }

   private void setupMergerExecutor() {
      this.mergerExecutor = Executors.newCachedThreadPool(this.getMergerThreadFactory());
   }

   private void setupTransactionBroker() {
      this.transactionBroker = new TransactionBroker(this.getRealm(), this);
   }

   private void setupOperationVisitor() {
      this.operationVisitor = new OperationVisitor(this.getRealm());
   }

   private void setupRecordComposer() {
      this.recordComposer = (RecordComposer)this.getRealm().getConfiguration().data.recordFormat.getComposer().apply(this.getRealm());
   }

   private void setupEventPublisher() {
      this.eventPublisher = (EventPublisher)this.getRealm().getConfiguration().data.recordFormat.getPublisher().apply(this.getRealm());
   }

   public Future delve(DelverEventHandler eventHandler) {
      try {
         return this.getDelverExecutor().submit(() -> {
            this.publishDatabaseStateEvent();
            this.mineDatabaseDictionary();
            MinerWork work = this.mineDatabaseLog(eventHandler);
            return work;
         });
      } catch (Exception var4) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var4);
         if (stageException != null) {
            throw stageException;
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1008, new Object[]{var4});
         }
      }
   }

   private MinerWork mineDatabaseDictionary() {
      LogVault.info(LogVault.$dictionary, "Launching dictionary load");
      Optional optional = null;
      MinerWork work = null;
      Future miner = null;

      StageException stageException;
      try {
         miner = this.getDelverExecutor().submit(() -> {
            return this.getRealm().getConfiguration().data.trackLobs() ? (new DictionaryMinerLarge(this.getRealm(), this)).mine() : (new DictionaryMiner(this.getRealm(), this)).mine();
         });
      } catch (Exception var8) {
         stageException = DataCollectorErrorResolver.getStageException(var8);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1007, new Object[]{var8});
      }

      try {
         optional = (Optional)miner.get();
         LogVault.info(LogVault.$dictionary, "Dictionary load finished successfully");
      } catch (InterruptedException var6) {
         LogVault.warn(LogVault.$dictionary, "Dictionary load was interrupted");
      } catch (Exception var7) {
         stageException = DataCollectorErrorResolver.getStageException(var7);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1004, new Object[]{var7});
      }

      if (optional.isPresent()) {
         work = (MinerWork)optional.get();
         return work;
      } else {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1005, new Object[]{optional == null ? "<null>" : "<empty>"});
      }
   }

   private MinerWork mineDatabaseLog(OracleCDCEventHandler eventHandler) {
      Optional optional = null;
      MinerWork work = null;
      Future miner = null;

      StageException stageException;
      try {
         miner = this.getDelverExecutor().submit(() -> {
            return ((LogMiner)this.getRealm().getConfiguration().oracle.databaseRole.getWorker().apply(new LogMinerWallet(this.getRealm(), eventHandler, this))).mine();
         });
      } catch (Exception var9) {
         stageException = DataCollectorErrorResolver.getStageException(var9);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1016, new Object[]{var9});
      }

      try {
         optional = (Optional)miner.get();
         LogVault.info(LogVault.$redolog, "Redo log ingestion finished successfully");
      } catch (InterruptedException var7) {
         LogVault.warn(LogVault.$redolog, "Redo log ingestion load was interrupted");
      } catch (Exception var8) {
         stageException = DataCollectorErrorResolver.getStageException(var8);
         if (stageException != null) {
            throw stageException;
         }

         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1017, new Object[]{var8});
      }

      if (optional.isPresent()) {
         work = (MinerWork)optional.get();
         return work;
      } else {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1018, new Object[]{optional == null ? "<null>" : "<empty>"});
      }
   }

   public void read(ReaderEnvelope envelope, long sequence, boolean endOfBatch, ReaderEventHandler eventHandler) {
      this.getRealm().getMeasures().getReaderRecordsInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive() && this.getRealm().isProducing()) {
         switch (((ReaderMessageLogMiner)envelope.getMessage()).getType()) {
            case RECORD:
               this.readRecord(envelope, sequence, endOfBatch, eventHandler);
               break;
            case EVENT:
               this.readEvent(envelope, sequence, endOfBatch, eventHandler);
               break;
            case NOTICE:
               this.readNotice(envelope, sequence, endOfBatch, eventHandler);
         }
      }

   }

   private void readRecord(ReaderEnvelope envelope, long sequence, boolean endOfBatch, ReaderEventHandler eventHandler) {
      Optional optional = this.transactionBroker.operation(envelope);
      if (optional.isPresent()) {
         OperationOutcome outcome = (OperationOutcome)optional.get();
         if (outcome.getTransaction() != null) {
            Transaction transaction = outcome.getTransaction();
            transaction.stream().forEach((operation) -> {
               if (!this.getRealm().getConfiguration().oracle.operationCodes.contains(operation.getRecord().getRow().getOperationCode()) && !this.getRealm().getConfiguration().data.lobOperationCodes.contains(operation.getRecord().getRow().getOperationCode()) && operation.getRecord().getRow().getOperationCode() != 7) {
                  if (LogVault.isTraceEnabled()) {
                     LogVault.trace((String)"Discarding operation as its type is not among the filtered ones: {}", (Object)operation);
                  }
               } else {
                  MergerMessageLogMiner message = new MergerMessageLogMiner();
                  message.setSignal(this.getSignal().getAndIncrement());
                  message.setIngested(null);
                  message.setData(operation);
                  eventHandler.getTargetQueue().publishEvent(eventHandler, message);
                  this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
               }

            });
         } else {
            MergerMessageLogMiner message;
            if (outcome.getOperation() != null) {
               message = new MergerMessageLogMiner();
               message.setSignal(this.getSignal().getAndIncrement());
               message.setIngested(null);
               message.setData(outcome.getOperation());
               eventHandler.getTargetQueue().publishEvent(eventHandler, message);
               this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
            }

            if (outcome.getEvent() != null) {
               message = new MergerMessageLogMiner();
               message.setSignal(this.getSignal().getAndIncrement());
               message.setType(EventType.EVENT);
               message.setEvent(outcome.getEvent());
               eventHandler.getTargetQueue().publishEvent(eventHandler, message);
               this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
            }
         }
      }

   }

   private void readEvent(ReaderEnvelope envelope, long sequence, boolean endOfBatch, ReaderEventHandler eventHandler) {
      MergerMessageLogMiner message = new MergerMessageLogMiner();
      message.setSignal(this.getSignal().getAndIncrement());
      message.setType(((ReaderMessageLogMiner)envelope.getMessage()).getType());
      message.setEvent(((ReaderMessageLogMiner)envelope.getMessage()).getEvent());
      eventHandler.getTargetQueue().publishEvent(eventHandler, message);
      this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
   }

   private void readNotice(ReaderEnvelope envelope, long sequence, boolean endOfBatch, ReaderEventHandler eventHandler) {
      switch (((ReaderMessageLogMiner)envelope.getMessage()).getNotice()) {
         case TRANSACTION_TIMEOUT:
            List evictedTransactions = this.transactionBroker.expire();
            evictedTransactions.forEach((transaction) -> {
               this.evictTransaction(transaction, eventHandler);
            });
            break;
         default:
            MergerMessageLogMiner message = new MergerMessageLogMiner();
            message.setSignal(this.getSignal().getAndIncrement());
            message.setType(((ReaderMessageLogMiner)envelope.getMessage()).getType());
            message.setNotice(((ReaderMessageLogMiner)envelope.getMessage()).getNotice());
            eventHandler.getTargetQueue().publishEvent(eventHandler, message);
            this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
      }

   }

   private void evictTransaction(Transaction transaction, ReaderEventHandler eventHandler) {
      switch (this.getRealm().getConfiguration().data.evictedTransactions) {
         case ABORT:
            transaction.clear();
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1092, new Object[]{transaction.toString()});
         case DISCARD:
            transaction.clear();
            if (LogVault.isDebugEnabled()) {
               LogVault.debug((String)"Discarding evicted transaction as eviction policy is {}: {}", (Object)EvictedTransactionValues.DISCARD.getLabel(), (Object)transaction);
            }
         case FORWARD:
            if (transaction.hasUnmatchedRecords()) {
               transaction.reportUnmatchedRecords();
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1194, new Object[]{transaction.toString()});
            }

            transaction.stream().forEach((operation) -> {
               this.evictOperation(operation, eventHandler);
            });
            transaction.clear();
            break;
         case ERROR:
            transaction.stream().forEach((operation) -> {
               this.evictOperation(operation, eventHandler);
            });
            transaction.clear();
            break;
         default:
            transaction.clear();
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1093, new Object[]{this.getRealm().getConfiguration().data.evictedTransactions, transaction.toString()});
      }

   }

   private void evictOperation(Operation operation, ReaderEventHandler eventHandler) {
      if (!this.getRealm().getConfiguration().oracle.operationCodes.contains(operation.getRecord().getRow().getOperationCode()) && !this.getRealm().getConfiguration().data.lobOperationCodes.contains(operation.getRecord().getRow().getOperationCode())) {
         if (LogVault.isTraceEnabled()) {
            LogVault.trace((String)"Discarding evicted operation as its type is not among the filtered ones: {}", (Object)operation);
         }
      } else {
         MergerMessageLogMiner message = new MergerMessageLogMiner();
         if (this.getRealm().getConfiguration().data.evictedTransactions == EvictedTransactionValues.ERROR) {
            message.setType(EventType.EVICTION);
         }

         message.setSignal(this.getSignal().getAndIncrement());
         message.setIngested(null);
         message.setData(operation);
         eventHandler.getTargetQueue().publishEvent(eventHandler, message);
         this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
      }

   }

   public void merge(MergerEnvelope envelope, long sequence, boolean endOfBatch, MergerEventHandler eventHandler) {
      this.getRealm().getMeasures().getMergerRecordsInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive() && this.getRealm().isProducing()) {
         this.operationVisitor.put(new Complex(eventHandler, (MergerMessageLogMiner)envelope.getMessage()));
      }

   }

   public Future interpret() {
      try {
         return this.getMergerExecutor().submit(() -> {
            while(this.operationVisitor.alive()) {
               Complex complex = this.pickVisitor();
               if (complex != null) {
                  WriterMessageLogMiner messagex;
                  switch (complex.getMessage().getType()) {
                     case RECORD:
                     case EVICTION:
                        boolean buffered = this.assembler.submit(complex);
                        if (!buffered) {
                           this.assembler.flushOrFail();
                           WriterMessageLogMiner message = new WriterMessageLogMiner();
                           message.setSignal(this.getSignal().getAndIncrement());
                           message.setData(complex.getRosetta());
                           message.setType(complex.getMessage().getType());
                           message.setNotice(complex.getMessage().getNotice());
                           complex.getEventHandler().getTargetQueue().publishEvent(complex.getEventHandler(), message);
                           this.getRealm().getMeasures().getMergerRecordsOutput().incrementAndGet();
                        }
                        break;
                     case EVENT:
                        messagex = new WriterMessageLogMiner();
                        messagex.setSignal(this.getSignal().getAndIncrement());
                        messagex.setType(complex.getMessage().getType());
                        messagex.setEvent(complex.getMessage().getEvent());
                        complex.getEventHandler().getTargetQueue().publishEvent(complex.getEventHandler(), messagex);
                        this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
                        break;
                     case NOTICE:
                        messagex = new WriterMessageLogMiner();
                        messagex.setSignal(this.getSignal().getAndIncrement());
                        messagex.setType(complex.getMessage().getType());
                        messagex.setNotice(complex.getMessage().getNotice());
                        complex.getEventHandler().getTargetQueue().publishEvent(complex.getEventHandler(), messagex);
                        this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
                  }
               }
            }

            this.assembler.flushOrFail();
            return new InterpreterWork();
         });
      } catch (Exception var3) {
         StageException stageException = DataCollectorErrorResolver.getStageException(var3);
         if (stageException != null) {
            throw stageException;
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1066, new Object[]{var3});
         }
      }
   }

   private Complex pickVisitor() {
      Complex requestComplex = this.operationVisitor.get();
      Complex responseComplex = null;
      if (requestComplex != null) {
         while(responseComplex == null && this.operationVisitor.alive()) {
            try {
               responseComplex = (Complex)requestComplex.getFuture().get(10L, TimeUnit.MILLISECONDS);
            } catch (TimeoutException var6) {
               try {
                  Thread.sleep(10L);
               } catch (InterruptedException var5) {
                  Thread.currentThread().interrupt();
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_1064, new Object[]{var5});
               }
            } catch (InterruptedException var7) {
               Thread.currentThread().interrupt();
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1064, new Object[]{var7});
            } catch (ExecutionException var8) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1071, new Object[]{var8});
            }
         }
      }

      if (!this.operationVisitor.alive()) {
         responseComplex = null;
      }

      return responseComplex;
   }

   public void write(WriterEnvelope envelope, long sequence, boolean endOfBatch, WriterEventHandler eventHandler) {
      this.getRealm().getMeasures().getWriterRecordsInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive() && this.getRealm().isProducing()) {
         if (this.getBatchContextWrapper() == null) {
            this.setBatchContextWrapper(new LogMinerBatchContextWrapper(this.getRealm()));
            this.getRealm().getMeasures().getWriterBatchesBuffer().incrementAndGet();
         }

         label25:
         switch (((WriterMessageLogMiner)envelope.getMessage()).getType()) {
            case RECORD:
               if (this.getRealm().operationsSettlementWhenWrongConsolidationOrderIssueHandling()) {
                  this.settleOperation(envelope);
               } else {
                  this.forwardOperation(envelope);
               }
               break;
            case EVENT:
               this.writeEvent(((WriterMessageLogMiner)envelope.getMessage()).getEvent());
               this.getRealm().getMeasures().getWriterRecordsBuffer().incrementAndGet();
               this.getBatchSize().incrementAndGet();
               break;
            case NOTICE:
               switch (((WriterMessageLogMiner)envelope.getMessage()).getNotice()) {
                  case BATCH_TIMEOUT:
                     this.writeBatch(eventHandler);
                     break label25;
                  default:
                     throw new StageException(OracleCDCOriginError.ORACLE_CDC_1091, new Object[]{((WriterMessageLogMiner)envelope.getMessage()).getNotice()});
               }
            case EVICTION:
               this.getRecordCount().incrementAndGet();
               this.writeEviction(this.recordComposer.compose(((WriterMessageLogMiner)envelope.getMessage()).getData()));
               this.getRealm().getMeasures().getWriterRecordsBuffer().incrementAndGet();
               this.getBatchSize().incrementAndGet();
         }

         if (this.getBatchSize().get() >= (long)this.getRealm().getMaxBatchSize() || this.batchAlarm.beep()) {
            this.writeBatch(eventHandler);
         }
      }

   }

   private void forwardOperation(WriterEnvelope envelope) {
      if (((WriterMessageLogMiner)envelope.getMessage()).getData().getLogMinerRecord().getRow().getOperationCode() == 7) {
         this.setBatchOffset(((WriterMessageLogMiner)envelope.getMessage()).getData().getOffset());
      } else {
         this.forwardRecord(envelope);
      }

   }

   private void settleOperation(WriterEnvelope envelope) {
      if (((WriterMessageLogMiner)envelope.getMessage()).getData().getLogMinerRecord().getRow().getOperationCode() == 7) {
         if (!this.clusteredRecordList.isEmpty()) {
            this.settleCluster();
            this.clusteredRecordList.forEach(this::forwardRecord);
            this.clusteredRecordList.clear();
         }

         this.forwardOperation(envelope);
         this.clusteredRecordLast = null;
      } else {
         ClusteredRecord clusteredRecord = new ClusteredRecord((WriterMessageLogMiner)envelope.getMessage(), this.recordComposer.compose(((WriterMessageLogMiner)envelope.getMessage()).getData()));
         if (this.clusteredRecordList.isEmpty()) {
            if (clusteredRecord.operation() == 2) {
               if (clusteredRecord.samePrimaryKeyAndOperation(this.clusteredRecordLast)) {
                  if (LogVault.isInfoEnabled()) {
                     LogVault.info((String)"Settle Operation Algorithm: Discarding DELETE operation as it is preceded by an equivalent one: {} - {}", (Object)(this.clusteredRecordLast == null ? "<No Last Clustered Record>" : this.clusteredRecordLast.toString()), (Object)clusteredRecord.toString());
                  }
               } else {
                  this.forwardRecord(clusteredRecord);
               }
            } else {
               this.clusteredRecordList.add(clusteredRecord);
            }
         } else if (clusteredRecord.operation() == 2) {
            this.settleCluster();
            this.clusteredRecordList.forEach(this::forwardRecord);
            this.clusteredRecordList.clear();
            this.forwardRecord(clusteredRecord);
         } else if (clusteredRecord.samePrimaryKey((ClusteredRecord)this.clusteredRecordList.get(0))) {
            this.clusteredRecordList.add(clusteredRecord);
         } else {
            this.settleCluster();
            this.clusteredRecordList.forEach(this::forwardRecord);
            this.clusteredRecordList.clear();
            this.clusteredRecordList.add(clusteredRecord);
         }

         this.clusteredRecordLast = clusteredRecord;
      }

   }

   private void settleCluster() {
      int insert = -1;
      if (this.clusteredRecordList.size() > 1) {
         ClusteredRecord cluster;
         for(int i = 0; i < this.clusteredRecordList.size(); ++i) {
            cluster = (ClusteredRecord)this.clusteredRecordList.get(i);
            if (cluster.getMessage().getData().getLogMinerRecord().getRow().getOperationCode() == 1) {
               if (insert == -1) {
                  insert = i;
               } else if (this.getRealm().getConfiguration().oracle.operationCodes.contains(Short.valueOf((short)3))) {
                  if (LogVault.isInfoEnabled()) {
                     LogVault.info((String)"Settle Operation Algorithm: Replacing inconsistent INSERT operation for an UPDATE operation: {}", (Object)StringUtils.join(new List[]{this.clusteredRecordList}));
                  }

                  cluster.getMessage().getData().getLogMinerRecord().getRow().setOperationCode(DatabaseOperation.UPDATE.code);
                  cluster.getMessage().getData().getLogMinerRecord().getRow().setOperation(DatabaseOperation.UPDATE.name);
               }
            }
         }

         if (insert > 0) {
            if (LogVault.isInfoEnabled()) {
               LogVault.info((String)"Settle Operation Algorithm: Moving INSERT operation as first operation in transaction segment: {}", (Object)StringUtils.join(new List[]{this.clusteredRecordList}));
            }

            cluster = (ClusteredRecord)this.clusteredRecordList.get(insert);
            this.clusteredRecordList.remove(insert);
            this.clusteredRecordList.add(0, cluster);
         }
      }

   }

   private void forwardRecord(WriterEnvelope envelope) {
      this.forwardRecord((WriterMessageLogMiner)envelope.getMessage());
   }

   private void forwardRecord(WriterMessageLogMiner message) {
      this.forwardRecord(message, this.recordComposer.compose(message.getData()));
   }

   private void forwardRecord(ClusteredRecord cluster) {
      this.forwardRecord(cluster.getMessage(), cluster.getDescriptor());
   }

   private void forwardRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      if (this.writeRecord(message, descriptor)) {
         this.getRecordCount().incrementAndGet();
         this.getRealm().getMeasures().getWriterRecordsBuffer().incrementAndGet();
         this.setBatchOffset(message.getData().getOffset());
         this.getBatchSize().incrementAndGet();
      }

   }

   private void writeBatch(WriterEventHandler eventHandler) {
      if (this.getBatchContextWrapper() != null && (this.getBatchSize().get() > 0L || this.getBatchOffset() != null)) {
         LogVault var10000 = LogVault.$offset;
         if (LogVault.isTraceEnabled()) {
            LogVault.trace((LogVault)LogVault.$offset, (String)"Writing batch: {} - {}", (Object)this.getBatchSize(), (Object)this.getBatchOffset());
         }

         SenderMessage message = new SenderMessage();
         message.setSignal(this.getSignal().incrementAndGet());
         message.setBatchContext(this.getBatchContextWrapper().stop());
         message.setOffset(this.getBatchOffset());
         message.setBatchSize(this.getBatchSize().get());
         long before = System.currentTimeMillis();
         eventHandler.getTargetQueue().publishEvent(eventHandler, message);
         long after = System.currentTimeMillis();
         this.getRealm().getMeasures().getWriterRecordsOutput().addAndGet(this.getBatchSize().get());
         this.getRealm().getMeasures().getWriterBatchesOutput().incrementAndGet();
         LogVault.debug("Time to place new batch in batch vault: {} ms - {} records - {} batches", after - before, this.getBatchSize().get(), this.getRealm().getMeasures().getWriterBatchesOutput().get());
         this.setBatchContextWrapper(null);
         this.getRecordCount().set(0L);
         this.getBatchSize().set(0L);
         this.setBatchOffset(null);
      }

   }

   private boolean writeRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      boolean written = false;
      if (descriptor.hasNotSupported()) {
         written = this.writeNotSupportedRecord(message, descriptor);
      } else if (descriptor.hasError()) {
         written = this.writeUnreadableRecord(message, descriptor);
      } else {
         written = this.writeGoodRecord(message, descriptor);
      }

      return written;
   }

   private boolean writeNotSupportedRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      boolean written = false;
      switch (this.getRealm().getConfiguration().data.unsupportedDataTypes) {
         case FORWARD:
            written = this.writeGoodRecord(message, descriptor);
         case DISCARD:
         default:
            break;
         case ERROR:
            this.getBatchContextWrapper().toError(descriptor.getRecord(), OracleCDCOriginError.ORACLE_CDC_0067, descriptor.getError());
            written = true;
            break;
         case ABORT:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0069, new Object[]{message.toString(), descriptor.toString(), descriptor.getError()});
      }

      return written;
   }

   private boolean writeUnreadableRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      boolean written = false;
      switch (this.getRealm().getConfiguration().data.unreadableColumnValues) {
         case FORWARD:
            written = this.writeGoodRecord(message, descriptor);
         case DISCARD:
         default:
            break;
         case ERROR:
            this.getBatchContextWrapper().toError(descriptor.getRecord(), OracleCDCOriginError.ORACLE_CDC_0066, descriptor.getError());
            written = true;
            break;
         case ABORT:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0068, new Object[]{message.toString(), descriptor.toString(), descriptor.getError()});
      }

      return written;
   }

   private boolean writeGoodRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      if (LogVault.isTraceEnabled(LogVault.$rows)) {
         LogVault.trace((LogVault)LogVault.$rows, (String)"Sending record to batch: {}", (Object)descriptor.getRecord());
      }

      return this.getBatchContextWrapper().addRecord(message, descriptor);
   }

   private void writeEviction(RecordDescriptor descriptor) {
      this.getBatchContextWrapper().toError(descriptor.getRecord(), OracleCDCOriginError.ORACLE_CDC_1094);
   }

   private void writeEvent(EventRecord event) {
      this.getBatchContextWrapper().toEvent(event);
   }

   public void send(SenderEnvelope envelope, long sequence, boolean endOfBatch, SenderEventHandler eventHandler) {
      this.getRealm().getMeasures().getSenderRecordsInput().addAndGet(((SenderMessage)envelope.getMessage()).getBatchSize().get());
      this.getRealm().getMeasures().getSenderBatchesInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && this.getRealm().isActive() && this.getRealm().isProducing()) {
         if (((SenderMessage)envelope.getMessage()).getOffset() != null) {
            ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).from(((SenderMessage)envelope.getMessage()).getOffset());
            ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).setDatabaseTimeZone((TimeZone)this.getCurrentDatabaseTimeZone().get());
            ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).setDatabaseIncarnation((BigDecimal)this.getCurrentDatabaseIncarnation().get());
            ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).setStartDatabaseInstant((LocalDateTime)this.getCurrentDatabaseInstant().get());
            ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).setStartDatabaseChange((BigDecimal)this.getCurrentDatabaseChange().get());
            this.getRealm().getOffsetManager().serialize();
         }

         if (LogVault.isDebugEnabled()) {
            LogVault.debug((String)"Sending batch with offset (entity): {}", (Object)(this.getRealm().getOffsetManager().getCurrentOffsetEntity() == null ? "<null>" : ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).toString()));
            LogVault.debug((String)"Sending batch with offset (string): {}", (Object)this.getRealm().getOffsetManager().getCurrentOffsetString());
         }

         if (!this.getRealm().getContext().processBatch(((SenderMessage)envelope.getMessage()).getBatchContext(), "offset", this.getRealm().getOffsetManager().getCurrentOffsetString())) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1159, new Object[0]);
         }

         this.getRealm().getMeasures().getSenderRecordsOutput().addAndGet(((SenderMessage)envelope.getMessage()).getBatchSize().get());
         this.getRealm().getMeasures().getSenderBatchesOutput().incrementAndGet();
      } else {
         LogVault.info("Discarding batch as pipeline is stopping");
      }

   }

   private TimeZone getCurrentDatabaseTimeZone(List issues) {
      TimeZone currentTimeZone = null;

      try {
         currentTimeZone = OracleSystemValues.getCurrentTimeZone(this.getRealm(), SessionScope.ROOT);
      } catch (StageError var4) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), var4.getErrorCode(), var4.getParameters()));
      }

      return currentTimeZone;
   }

   private DatabaseState getCurrentDatabaseState(List issues) {
      DatabaseState currentDatabaseState = null;

      try {
         currentDatabaseState = OracleSystemValues.getCurrentDatabaseState(this.getRealm(), SessionScope.OWNER);
      } catch (StageError var4) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), var4.getErrorCode(), var4.getParameters()));
      }

      return currentDatabaseState;
   }

   private BigDecimal getCurrentDatabaseIncarnation(List issues) {
      BigDecimal currentIncarnation = null;

      try {
         currentIncarnation = OracleSystemValues.getCurrentDatabaseIncarnation(this.getRealm(), SessionScope.ROOT);
      } catch (StageError var4) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), var4.getErrorCode(), var4.getParameters()));
      }

      return currentIncarnation;
   }

   private LocalDateTime getCurrentDatabaseInstant(List issues) {
      LocalDateTime currentInstant = null;

      try {
         currentInstant = OracleSystemValues.getCurrentDatabaseInstant(this.getRealm(), SessionScope.ROOT);
      } catch (StageError var4) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.INITIAL_INSTANT.getLabel(), var4.getErrorCode(), var4.getParameters()));
      }

      return currentInstant;
   }

   private BigDecimal getCurrentDatabaseSystemChange(List issues) {
      BigDecimal currentInstant = null;

      try {
         currentInstant = OracleSystemValues.getCurrentDatabaseSystemChange(this.getRealm(), SessionScope.ROOT);
      } catch (StageError var4) {
         issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.INITIAL_CHANGE.getLabel(), var4.getErrorCode(), var4.getParameters()));
      }

      return currentInstant;
   }

   private void publishDatabaseStateEvent() {
      try {
         this.eventPublisher.composeEvent(this.getRealm());
      } catch (StageError var2) {
         throw new StageException(var2.getErrorCode(), var2.getParameters());
      }
   }

   public void buildReaderMessage(ReaderEnvelope envelope, long sequence, ReaderMessageLogMiner message) {
      envelope.setMessage(message);
   }

   public void buildMergerMessage(MergerEnvelope envelope, long sequence, MergerMessageLogMiner message) {
      envelope.setMessage(message);
   }

   public void buildWriterMessage(WriterEnvelope envelope, long sequence, WriterMessageLogMiner message) {
      envelope.setMessage(message);
   }

   public void buildSenderMessage(SenderEnvelope envelope, long sequence, SenderMessage message) {
      envelope.setMessage(message);
   }

   public ThreadFactory getDelverThreadFactory() {
      return this.delverThreadFactory;
   }

   public ExecutorService getDelverExecutor() {
      return this.delverExecutor;
   }

   public ThreadFactory getMergerThreadFactory() {
      return this.mergerThreadFactory;
   }

   public ExecutorService getMergerExecutor() {
      return this.mergerExecutor;
   }

   public AtomicReference getCurrentDatabaseIncarnation() {
      return this.currentDatabaseIncarnation;
   }

   public AtomicReference getCurrentDatabaseInstant() {
      return this.currentDatabaseInstant;
   }

   public AtomicReference getCurrentDatabaseChange() {
      return this.currentDatabaseChange;
   }

   public EventPublisher getEventPublisher() {
      return this.eventPublisher;
   }

   public LogMinerBase getLogMinerBase() {
      return this.logMinerBase;
   }
}
