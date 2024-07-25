package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.transaction;

import com.googlecode.cqengine.resultset.ResultSet;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventAction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventOrigin;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.OracleConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.TruncateHandlingValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerMark;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Operation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.OperationOutcome;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Transaction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.DictionaryMiner;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.DictionaryMinerLarge;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner.DictionaryTracker;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.EvictionReason;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.TransactionState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.TransactionStep;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryOperationType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.Rollback;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarReport;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderMessageLogMiner;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.event.Level;

public class TransactionBroker {
   private final OracleCDCOriginRealm realm;
   private final LogMinerHandler handler;
   private final DictionaryMiner dictionaryMiner;
   private final TransactionMediator transactions;

   public TransactionBroker(OracleCDCOriginRealm realm, LogMinerHandler handler) {
      this.realm = realm;
      this.handler = handler;
      this.dictionaryMiner = (DictionaryMiner)(realm.getConfiguration().data.trackLobs() ? new DictionaryMinerLarge(realm, this.handler) : new DictionaryMiner(realm, this.handler));
      this.transactions = new TransactionMediator(realm);
   }

   public Optional operation(ReaderEnvelope envelope) {
      this.handler.getTransactionRecordDatabase().set(((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow());
      this.handler.getTransactionRecordDatabaseInstant().set(((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getTimestamp());
      this.handler.getTransactionRecordServerInstant().set(LocalDateTime.now());
      Optional optional = Optional.empty();
      LogMinerContent row = ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow();
      boolean currentLogMinerMarkAfter = row.isFuzzy() || this.getCurrentLogMinerMark() != null && this.getCurrentLogMinerMark().after(row.getChange(), row.getRecordSetId(), row.getSqlSequenceNumber(), row.getRowId());
      if (LogVault.isTraceEnabled(LogVault.$offset)) {
         LogVault.trace(LogVault.$offset, "Transacting record group: / {} / {} / {} / {} / {} / {} / {} /", ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().isFuzzy(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getChange(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRecordSetId(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getSqlSequenceNumber(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRowId(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getTransaction(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getOperation());
         LogVault.trace((LogVault)LogVault.$offset, (String)"+ Session Mark: {} - {}", (Object)(this.getSessionLogMinerMark() == null ? "<null>" : this.getSessionLogMinerMark().hashCode()), (Object)this.getSessionLogMinerMark());
         LogVault.trace((LogVault)LogVault.$offset, (String)"+ Pending Mark: {} - {}", (Object)(this.getPendingLogMinerMark() == null ? "<null>" : this.getPendingLogMinerMark().hashCode()), (Object)this.getPendingLogMinerMark());
         LogVault.trace((LogVault)LogVault.$offset, (String)"+ Current Mark: {} - {}", (Object)(this.getCurrentLogMinerMark() == null ? "<null>" : this.getCurrentLogMinerMark().hashCode()), (Object)this.getCurrentLogMinerMark());
         LogVault.trace((LogVault)LogVault.$offset, (String)"+ After? {}", (Object)currentLogMinerMarkAfter);
      }

      switch (((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getOperationCode()) {
         case 1:
            if (((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRollback().equals(Rollback.YES.value)) {
               this.insertRollbackOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            } else {
               this.insertOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            }
            break;
         case 2:
            if (((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRollback().equals(Rollback.YES.value)) {
               this.deleteRollbackOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            } else {
               this.deleteOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            }
            break;
         case 3:
            if (((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRollback().equals(Rollback.YES.value)) {
               this.updateRollbackOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            } else {
               this.updateOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            }
            break;
         case 5:
            optional = this.ddlOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            break;
         case 6:
            this.startTransaction(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            break;
         case 7:
            Optional commit = this.commitTransaction(((ReaderMessageLogMiner)envelope.getMessage()).getData(), currentLogMinerMarkAfter);
            optional = Optional.ofNullable(commit.isPresent() ? new OperationOutcome((Transaction)commit.get()) : null);
            break;
         case 10:
            if (((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRollback().equals(Rollback.YES.value)) {
               this.lobWriteRollbackOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            } else {
               this.lobWriteOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            }
            break;
         case 11:
            if (((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRollback().equals(Rollback.YES.value)) {
               this.lobTrimRollbackOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            } else {
               this.lobTrimOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            }
            break;
         case 29:
            if (((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow().getRollback().equals(Rollback.YES.value)) {
               this.lobEraseRollbackOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            } else {
               this.lobEraseOperation(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            }
            break;
         case 34:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1048, new Object[]{((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getTable()});
         case 36:
            this.rollbackTransaction(((ReaderMessageLogMiner)envelope.getMessage()).getData());
            break;
         case 255:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1170, new Object[]{((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getTable()});
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1049, new Object[]{((ReaderMessageLogMiner)envelope.getMessage()).getData().getRow(), ((ReaderMessageLogMiner)envelope.getMessage()).getData().getTable()});
      }

      return optional;
   }

   public Optional ddlOperation(LogMinerRecord record) {
      Optional outcome = null;
      if (OracleDictionaryOperationType.TRUNCATE_TABLE.accepts(record.getRow().getRedoStatement())) {
         outcome = this.truncateTable(record);
      } else {
         if (LogVault.isDebugEnabled()) {
            LogVault.debug((String)OracleCDCOriginError.ORACLE_CDC_1037.getMessage(), (Object)record.getRow(), (Object)record.getTable());
         }

         outcome = Optional.empty();
      }

      return outcome;
   }

   public Optional truncateTable(LogMinerRecord record) {
      OperationOutcome outcome = null;
      if (this.dictionaryMiner.filterDictionaryChange(record.getTable(), record.getRow())) {
         PlSqlGrammarReport report = (new DictionaryTracker(this.realm)).parseDictionaryChange(record.getTable(), record.getRow(), Optional.of(OracleDictionaryOperationType.TRUNCATE_TABLE));
         if (report != null && report.tableOperation != null && report.edited) {
            if (report.tableOperation == OracleDictionaryOperationType.TRUNCATE_TABLE) {
               Operation operation = null;
               EventRecord eventRecord = null;
               if (this.realm.getConfiguration().oracle.truncateHandling == TruncateHandlingValues.RECORD || this.realm.getConfiguration().oracle.truncateHandling == TruncateHandlingValues.BOTH) {
                  operation = new Operation();
                  operation.setRecord(this.realm, record, this.transactions.getOldestTransaction());
               }

               if (this.realm.getConfiguration().oracle.truncateHandling == TruncateHandlingValues.EVENT || this.realm.getConfiguration().oracle.truncateHandling == TruncateHandlingValues.BOTH) {
                  eventRecord = this.handler.getEventPublisher().composeEvent(MinedTableEventTask.TRUNCATED, MinedTableEventAction.CLEAR, MinedTableEventOrigin.TRACKING, record.getRow().getRedoStatement(), record.getRow().getTimestamp(), record.getRow().getChange(), record.getTable());
               }

               outcome = new OperationOutcome(operation, eventRecord);
            } else {
               LogVault.debug((String)"Ignoring non-TRUNCATE operation in DML processing: {} - {}", (Object)record, (Object)report);
            }
         }
      } else {
         LogVault.debug((String)"Discarding DDL operation as it does not fulfil the criteria to be parsed: {} - {}", (Object)record.getRow());
      }

      return Optional.ofNullable(outcome);
   }

   public Optional startTransaction(LogMinerRecord record) {
      Transaction entry = this.transactions.discoverTransaction(record);
      Transaction transaction;
      if (entry == null) {
         transaction = new Transaction(this.realm, record);
         this.transactions.addTransaction(transaction, record);
         this.realm.getMeasures().getReaderTotalTransactions().incrementAndGet();
         this.realm.getMeasures().getReaderTotalEmptyTransactions().incrementAndGet();
         this.realm.getMeasures().getReaderCurrentTransactions().incrementAndGet();
         this.realm.getMeasures().getReaderCurrentEmptyTransactions().incrementAndGet();
         this.realm.getMeasures().getReaderStartActions().incrementAndGet();
      } else {
         if (record.getRow().getOperationCode() == DatabaseOperation.START.code) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1038, new Object[]{record, entry});
         }

         transaction = entry;
      }

      return Optional.ofNullable(transaction);
   }

   public Optional rollbackTransaction(LogMinerRecord record) {
      Transaction transaction = null;
      Transaction entry = this.transactions.discoverTransaction(record);
      if (entry == null) {
         this.realm.getMeasures().getReaderRollbackActions().incrementAndGet();
         this.realm.getMeasures().getReaderIgnoredRollbackActions().incrementAndGet();
      } else {
         transaction = entry;
         if (entry.getState() != TransactionState.EVICTED) {
            entry.setStep(TransactionStep.ROLLBACK);
            entry.setRollbackLandmark(record.getRow());
            this.transactions.removeTransaction(entry);
            this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
            this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
            this.realm.getMeasures().getReaderRollbackActions().incrementAndGet();
            this.realm.getMeasures().getReaderAcceptedRollbackActions().incrementAndGet();
            if (entry.isEmpty()) {
               this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
            } else {
               this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
            }

            this.realm.getMeasures().getReaderTotalOperations().addAndGet(-entry.size());
            this.realm.getMeasures().getReaderCurrentOperations().addAndGet(-entry.size());
            this.realm.getMeasures().getReaderTotalOperationsInsert().addAndGet(-entry.getInserts().get());
            this.realm.getMeasures().getReaderCurrentOperationsInsert().addAndGet(-entry.getInserts().get());
            this.realm.getMeasures().getReaderTotalOperationsUpdate().addAndGet(-entry.getUpdates().get());
            this.realm.getMeasures().getReaderCurrentOperationsUpdate().addAndGet(-entry.getUpdates().get());
            this.realm.getMeasures().getReaderTotalOperationsDelete().addAndGet(-entry.getDeletes().get());
            this.realm.getMeasures().getReaderCurrentOperationsDelete().addAndGet(-entry.getDeletes().get());
            this.realm.getMeasures().getReaderTotalOperationsLobWrite().addAndGet(-entry.getLobWrites().get());
            this.realm.getMeasures().getReaderCurrentOperationsLobWrite().addAndGet(-entry.getLobWrites().get());
            this.realm.getMeasures().getReaderTotalOperationsLobErase().addAndGet(-entry.getLobErases().get());
            this.realm.getMeasures().getReaderCurrentOperationsLobErase().addAndGet(-entry.getLobErases().get());
            this.realm.getMeasures().getReaderTotalOperationsLobTrim().addAndGet(-entry.getLobTrims().get());
            this.realm.getMeasures().getReaderCurrentOperationsLobTrim().addAndGet(-entry.getLobTrims().get());
         } else {
            this.realm.getMeasures().getReaderRollbackActions().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedRollbackActions().incrementAndGet();
            transaction = null;
         }
      }

      return Optional.ofNullable(transaction);
   }

   public Optional commitTransaction(LogMinerRecord record, boolean currentLogMinerMarkAfter) {
      Transaction transaction = null;
      Transaction entry = this.transactions.discoverTransaction(record);
      if (entry == null) {
         this.realm.getMeasures().getReaderCommitActions().incrementAndGet();
         this.realm.getMeasures().getReaderIgnoredCommitActions().incrementAndGet();
      } else {
         transaction = entry;
         if (entry.getState() != TransactionState.EVICTED) {
            if (currentLogMinerMarkAfter) {
               LogVault.info((String)"Omitting transaction {} as it has been committed before pipeline starting offset: {}", (Object)entry, (Object)this.getCurrentLogMinerMark());
               this.transactions.removeTransaction(entry);
               transaction = null;
            } else {
               if (LogVault.isTraceEnabled(LogVault.$offset)) {
                  LogVault.trace(LogVault.$offset, "Welcoming record group: / {} / {} / {} / {} / {} / {} /", record.getRow().getChange(), record.getRow().getRecordSetId(), record.getRow().getSqlSequenceNumber(), record.getRow().getRowId(), record.getRow().getTransaction(), record.getRow().getOperation());
               }

               if (entry.hasUnmatchedRecords()) {
                  entry.reportUnmatchedRecords();
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_1193, new Object[]{entry.toString()});
               }

               entry.setStep(TransactionStep.COMMIT);
               entry.setCommitLandmark(record.getRow());
               this.transactions.removeTransaction(entry);
               this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
               int commitExtraOperation = 0;
               if (entry.isEmpty()) {
                  this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
                  Operation operation = new Operation();
                  operation.setRecord(this.realm, record, this.transactions.getOldestTransaction(entry));
                  if (!entry.add(operation)) {
                     throw new StageException(OracleCDCOriginError.ORACLE_CDC_1138, new Object[]{record, entry, operation});
                  }

                  commitExtraOperation = 1;
               } else {
                  this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
               }

               this.realm.getMeasures().getReaderCommitActions().incrementAndGet();
               this.realm.getMeasures().getReaderAcceptedCommitActions().incrementAndGet();
               this.realm.getMeasures().getReaderCurrentOperations().addAndGet(-entry.size() + (long)commitExtraOperation);
               this.realm.getMeasures().getReaderCurrentOperationsInsert().addAndGet(-entry.getInserts().get());
               this.realm.getMeasures().getReaderCurrentOperationsUpdate().addAndGet(-entry.getUpdates().get());
               this.realm.getMeasures().getReaderCurrentOperationsDelete().addAndGet(-entry.getDeletes().get());
            }
         } else {
            this.realm.getMeasures().getReaderCommitActions().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedCommitActions().incrementAndGet();
            transaction = null;
         }
      }

      if (transaction != null) {
         transaction.calibrate();
      }

      return Optional.ofNullable(transaction);
   }

   public Optional insertOperation(LogMinerRecord record) {
      Operation operation = null;
      Optional optional = this.startTransaction(record);
      if (optional.isPresent()) {
         Transaction transaction = (Transaction)optional.get();
         if (transaction.getState() != TransactionState.EVICTED) {
            transaction.setStep(TransactionStep.APPLY);
            transaction.setOperationLandmark(record.getRow());
            this.transactions.updateTransaction(transaction);
            operation = new Operation();
            operation.setRecord(this.realm, record, this.transactions.getOldestTransaction(transaction));
            this.realm.getMeasures().getReaderTotalOperations().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().incrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsInsert().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsInsert().incrementAndGet();
            if (transaction.isEmpty()) {
               this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().incrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().incrementAndGet();
            }

            if (!transaction.add(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1045, new Object[]{record, transaction, operation});
            }

            transaction.getInserts().incrementAndGet();
         } else {
            this.realm.getMeasures().getReaderAbandonedOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedOperationsInsert().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderDiscardedOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedOperationsInsert().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional updateOperation(LogMinerRecord record) {
      Operation operation = null;
      Optional optional = this.startTransaction(record);
      if (optional.isPresent()) {
         Transaction transaction = (Transaction)optional.get();
         if (transaction.getState() != TransactionState.EVICTED) {
            transaction.setStep(TransactionStep.APPLY);
            transaction.setOperationLandmark(record.getRow());
            this.transactions.updateTransaction(transaction);
            operation = new Operation();
            operation.setRecord(this.realm, record, this.transactions.getOldestTransaction(transaction));
            this.realm.getMeasures().getReaderTotalOperations().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().incrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsUpdate().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsUpdate().incrementAndGet();
            if (transaction.isEmpty()) {
               this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().incrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().incrementAndGet();
            }

            if (!transaction.add(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1046, new Object[]{record, transaction, operation});
            }

            transaction.getUpdates().incrementAndGet();
         } else {
            this.realm.getMeasures().getReaderAbandonedOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedOperationsUpdate().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderDiscardedOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedOperationsUpdate().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional deleteOperation(LogMinerRecord record) {
      Operation operation = null;
      Optional optional = this.startTransaction(record);
      if (optional.isPresent()) {
         Transaction transaction = (Transaction)optional.get();
         if (transaction.getState() != TransactionState.EVICTED) {
            transaction.setStep(TransactionStep.APPLY);
            transaction.setOperationLandmark(record.getRow());
            this.transactions.updateTransaction(transaction);
            operation = new Operation();
            operation.setRecord(this.realm, record, this.transactions.getOldestTransaction(transaction));
            this.realm.getMeasures().getReaderTotalOperations().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().incrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsDelete().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsDelete().incrementAndGet();
            if (transaction.isEmpty()) {
               this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().incrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().incrementAndGet();
            }

            if (!transaction.add(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1047, new Object[]{record, transaction, operation});
            }

            transaction.getDeletes().incrementAndGet();
         } else {
            this.realm.getMeasures().getReaderAbandonedOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedOperationsDelete().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderDiscardedOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedOperationsDelete().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional lobWriteOperation(LogMinerRecord record) {
      Operation operation = null;
      Optional optional = this.startTransaction(record);
      if (optional.isPresent()) {
         Transaction transaction = (Transaction)optional.get();
         if (transaction.getState() != TransactionState.EVICTED) {
            transaction.setStep(TransactionStep.APPLY);
            transaction.setOperationLandmark(record.getRow());
            this.transactions.updateTransaction(transaction);
            operation = new Operation();
            operation.setRecord(this.realm, record, this.transactions.getOldestTransaction(transaction));
            this.realm.getMeasures().getReaderTotalOperations().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().incrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsLobWrite().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsLobWrite().incrementAndGet();
            if (transaction.isEmpty()) {
               this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().incrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().incrementAndGet();
            }

            if (!transaction.add(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1203, new Object[]{record, transaction, operation});
            }

            transaction.getLobWrites().incrementAndGet();
         } else {
            this.realm.getMeasures().getReaderAbandonedOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedOperationsLobWrite().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderDiscardedOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedOperationsLobWrite().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional lobEraseOperation(LogMinerRecord record) {
      Operation operation = null;
      Optional optional = this.startTransaction(record);
      if (optional.isPresent()) {
         Transaction transaction = (Transaction)optional.get();
         if (transaction.getState() != TransactionState.EVICTED) {
            transaction.setStep(TransactionStep.APPLY);
            transaction.setOperationLandmark(record.getRow());
            this.transactions.updateTransaction(transaction);
            operation = new Operation();
            operation.setRecord(this.realm, record, this.transactions.getOldestTransaction(transaction));
            this.realm.getMeasures().getReaderTotalOperations().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().incrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsLobErase().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsLobErase().incrementAndGet();
            if (transaction.isEmpty()) {
               this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().incrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().incrementAndGet();
            }

            if (!transaction.add(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1204, new Object[]{record, transaction, operation});
            }

            transaction.getLobErases().incrementAndGet();
         } else {
            this.realm.getMeasures().getReaderAbandonedOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedOperationsLobErase().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderDiscardedOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedOperationsLobErase().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional lobTrimOperation(LogMinerRecord record) {
      Operation operation = null;
      Optional optional = this.startTransaction(record);
      if (optional.isPresent()) {
         Transaction transaction = (Transaction)optional.get();
         if (transaction.getState() != TransactionState.EVICTED) {
            transaction.setStep(TransactionStep.APPLY);
            transaction.setOperationLandmark(record.getRow());
            this.transactions.updateTransaction(transaction);
            operation = new Operation();
            operation.setRecord(this.realm, record, this.transactions.getOldestTransaction(transaction));
            this.realm.getMeasures().getReaderTotalOperations().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().incrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsLobTrim().incrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsLobTrim().incrementAndGet();
            if (transaction.isEmpty()) {
               this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().incrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().incrementAndGet();
            }

            if (!transaction.add(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1205, new Object[]{record, transaction, operation});
            }

            transaction.getLobTrims().incrementAndGet();
         } else {
            this.realm.getMeasures().getReaderAbandonedOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAbandonedOperationsLobTrim().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderDiscardedOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedOperationsLobErase().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional insertRollbackOperation(LogMinerRecord record) {
      if (!record.getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
         this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1174, record);
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1174, new Object[]{record, record});
      } else {
         Operation operation = null;
         Transaction entry = this.transactions.discoverTransaction(record);
         this.realm.getMeasures().getReaderRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderRollbackOperationsInsert().incrementAndGet();
         if (entry == null) {
            this.realm.getMeasures().getReaderDiscardedRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderDiscardedRollbackOperationsInsert().incrementAndGet();
         } else {
            Transaction transaction = entry;
            if (entry.getState() == TransactionState.EVICTED) {
               this.realm.getMeasures().getReaderAbandonedRollbackOperations().incrementAndGet();
               this.realm.getMeasures().getReaderAbandonedRollbackOperationsInsert().incrementAndGet();
            } else {
               do {
                  operation = this.transactions.lookupOperation(transaction, record);
                  if (operation != null) {
                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.DELETE.code) {
                           if (!this.realm.ignoreUnmatchedRollbackOperationIssue()) {
                              this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1061, record);
                              throw new StageException(OracleCDCOriginError.ORACLE_CDC_1061, new Object[]{record, operation});
                           }

                           transaction.saveUnmatchedRecord(record, OracleCDCOriginError.ORACLE_CDC_1061);
                        }
                     } else if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.UPDATE.code) {
                        if (!this.realm.ignoreUnmatchedRollbackOperationIssue()) {
                           this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1177, record);
                           throw new StageException(OracleCDCOriginError.ORACLE_CDC_1177, new Object[]{record, operation});
                        }

                        transaction.saveUnmatchedRecord(record, OracleCDCOriginError.ORACLE_CDC_1177);
                     }

                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        this.realm.getMeasures().getReaderAcceptedRollbackOperations().incrementAndGet();
                        this.realm.getMeasures().getReaderAcceptedRollbackOperationsInsert().incrementAndGet();
                        transaction.getDeletes().decrementAndGet();
                     } else {
                        transaction.getUpdates().decrementAndGet();
                     }

                     if (!transaction.remove(operation)) {
                        throw new StageException(OracleCDCOriginError.ORACLE_CDC_1050, new Object[]{record, transaction, operation});
                     }

                     if (transaction.isEmpty()) {
                        this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
                        this.transactions.removeTransaction(transaction);
                     }

                     this.realm.getMeasures().getReaderTotalOperations().decrementAndGet();
                     this.realm.getMeasures().getReaderCurrentOperations().decrementAndGet();
                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        this.realm.getMeasures().getReaderTotalOperationsDelete().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentOperationsDelete().decrementAndGet();
                     } else {
                        this.realm.getMeasures().getReaderTotalOperationsUpdate().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentOperationsUpdate().decrementAndGet();
                     }
                  } else {
                     this.realm.getMeasures().getReaderIgnoredRollbackOperations().incrementAndGet();
                     this.realm.getMeasures().getReaderIgnoredRollbackOperationsInsert().incrementAndGet();
                  }
               } while(operation != null && operation.getRecord().getRow().getSequence().compareTo(OracleConstants.FIRST_SEQUENCE) > 0);

               transaction.setStep(TransactionStep.ROLLBACK);
               transaction.setRollbackLandmark(record.getRow());
               this.transactions.updateTransaction(transaction);
            }
         }

         return Optional.ofNullable(operation);
      }
   }

   public Optional updateRollbackOperation(LogMinerRecord record) {
      if (!record.getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
         this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1175, record);
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1175, new Object[]{record, record});
      } else {
         Operation operation = null;
         Transaction entry = this.transactions.discoverTransaction(record);
         this.realm.getMeasures().getReaderRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderRollbackOperationsUpdate().incrementAndGet();
         if (entry == null) {
            this.realm.getMeasures().getReaderDiscardedRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderDiscardedRollbackOperationsUpdate().incrementAndGet();
         } else {
            Transaction transaction = entry;
            if (entry.getState() == TransactionState.EVICTED) {
               this.realm.getMeasures().getReaderAbandonedRollbackOperations().incrementAndGet();
               this.realm.getMeasures().getReaderAbandonedRollbackOperationsUpdate().incrementAndGet();
            } else {
               do {
                  operation = this.transactions.lookupOperation(transaction, record);
                  if (operation != null) {
                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.UPDATE.code) {
                           if (!this.realm.ignoreUnmatchedRollbackOperationIssue()) {
                              this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1062, record);
                              throw new StageException(OracleCDCOriginError.ORACLE_CDC_1062, new Object[]{record, operation});
                           }

                           transaction.saveUnmatchedRecord(record, OracleCDCOriginError.ORACLE_CDC_1062);
                        }
                     } else if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.UPDATE.code) {
                        if (!this.realm.ignoreUnmatchedRollbackOperationIssue()) {
                           this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1178, record);
                           throw new StageException(OracleCDCOriginError.ORACLE_CDC_1178, new Object[]{record, operation});
                        }

                        transaction.saveUnmatchedRecord(record, OracleCDCOriginError.ORACLE_CDC_1178);
                     }

                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        this.realm.getMeasures().getReaderAcceptedRollbackOperations().incrementAndGet();
                        this.realm.getMeasures().getReaderAcceptedRollbackOperationsUpdate().incrementAndGet();
                        transaction.getUpdates().decrementAndGet();
                     } else {
                        transaction.getUpdates().decrementAndGet();
                     }

                     if (!transaction.remove(operation)) {
                        throw new StageException(OracleCDCOriginError.ORACLE_CDC_1051, new Object[]{record, transaction, operation});
                     }

                     if (transaction.isEmpty()) {
                        this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
                        this.transactions.removeTransaction(transaction);
                     }

                     this.realm.getMeasures().getReaderTotalOperations().decrementAndGet();
                     this.realm.getMeasures().getReaderCurrentOperations().decrementAndGet();
                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        this.realm.getMeasures().getReaderTotalOperationsUpdate().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentOperationsUpdate().decrementAndGet();
                     } else {
                        this.realm.getMeasures().getReaderTotalOperationsUpdate().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentOperationsUpdate().decrementAndGet();
                     }
                  } else {
                     this.realm.getMeasures().getReaderIgnoredRollbackOperations().incrementAndGet();
                     this.realm.getMeasures().getReaderIgnoredRollbackOperationsUpdate().incrementAndGet();
                  }
               } while(operation != null && operation.getRecord().getRow().getSequence().compareTo(OracleConstants.FIRST_SEQUENCE) > 0);

               transaction.setStep(TransactionStep.ROLLBACK);
               transaction.setRollbackLandmark(record.getRow());
               this.transactions.updateTransaction(transaction);
            }
         }

         return Optional.ofNullable(operation);
      }
   }

   public Optional deleteRollbackOperation(LogMinerRecord record) {
      if (!record.getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
         this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1176, record);
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1176, new Object[]{record, record});
      } else {
         Operation operation = null;
         Transaction entry = this.transactions.discoverTransaction(record);
         this.realm.getMeasures().getReaderRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderRollbackOperationsDelete().incrementAndGet();
         if (entry == null) {
            this.realm.getMeasures().getReaderDiscardedRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderDiscardedRollbackOperationsDelete().incrementAndGet();
         } else {
            Transaction transaction = entry;
            if (entry.getState() == TransactionState.EVICTED) {
               this.realm.getMeasures().getReaderAbandonedRollbackOperations().incrementAndGet();
               this.realm.getMeasures().getReaderAbandonedRollbackOperationsDelete().incrementAndGet();
            } else {
               do {
                  operation = this.transactions.lookupOperation(transaction, record);
                  if (operation != null) {
                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.INSERT.code) {
                           if (!this.realm.ignoreUnmatchedRollbackOperationIssue()) {
                              this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1063, record);
                              throw new StageException(OracleCDCOriginError.ORACLE_CDC_1063, new Object[]{record, operation});
                           }

                           transaction.saveUnmatchedRecord(record, OracleCDCOriginError.ORACLE_CDC_1063);
                        }
                     } else if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.UPDATE.code) {
                        if (!this.realm.ignoreUnmatchedRollbackOperationIssue()) {
                           this.dumpTransactions(OracleCDCOriginError.ORACLE_CDC_1179, record);
                           throw new StageException(OracleCDCOriginError.ORACLE_CDC_1179, new Object[]{record, operation});
                        }

                        transaction.saveUnmatchedRecord(record, OracleCDCOriginError.ORACLE_CDC_1179);
                     }

                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        this.realm.getMeasures().getReaderAcceptedRollbackOperations().incrementAndGet();
                        this.realm.getMeasures().getReaderAcceptedRollbackOperationsDelete().incrementAndGet();
                        transaction.getInserts().decrementAndGet();
                     } else {
                        transaction.getUpdates().decrementAndGet();
                     }

                     if (!transaction.remove(operation)) {
                        throw new StageException(OracleCDCOriginError.ORACLE_CDC_1052, new Object[]{record, transaction, operation});
                     }

                     if (transaction.isEmpty()) {
                        this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
                        this.transactions.removeTransaction(transaction);
                     }

                     this.realm.getMeasures().getReaderTotalOperations().decrementAndGet();
                     this.realm.getMeasures().getReaderCurrentOperations().decrementAndGet();
                     if (operation.getRecord().getRow().getSequence().equals(OracleConstants.FIRST_SEQUENCE)) {
                        this.realm.getMeasures().getReaderTotalOperationsInsert().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentOperationsInsert().decrementAndGet();
                     } else {
                        this.realm.getMeasures().getReaderTotalOperationsUpdate().decrementAndGet();
                        this.realm.getMeasures().getReaderCurrentOperationsUpdate().decrementAndGet();
                     }
                  } else {
                     this.realm.getMeasures().getReaderIgnoredRollbackOperations().incrementAndGet();
                     this.realm.getMeasures().getReaderIgnoredRollbackOperationsDelete().incrementAndGet();
                  }
               } while(operation != null && operation.getRecord().getRow().getSequence().compareTo(OracleConstants.FIRST_SEQUENCE) > 0);

               transaction.setStep(TransactionStep.ROLLBACK);
               transaction.setRollbackLandmark(record.getRow());
               this.transactions.updateTransaction(transaction);
            }
         }

         return Optional.ofNullable(operation);
      }
   }

   public Optional lobWriteRollbackOperation(LogMinerRecord record) {
      Operation operation = null;
      Transaction entry = this.transactions.discoverTransaction(record);
      this.realm.getMeasures().getReaderRollbackOperations().incrementAndGet();
      this.realm.getMeasures().getReaderRollbackOperationsLobWrite().incrementAndGet();
      if (entry == null) {
         this.realm.getMeasures().getReaderDiscardedRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedRollbackOperationsLobWrite().incrementAndGet();
      } else if (entry.getState() != TransactionState.EVICTED) {
         entry.setStep(TransactionStep.ROLLBACK);
         entry.setRollbackLandmark(record.getRow());
         this.transactions.updateTransaction(entry);
         operation = this.transactions.lookupOperation(entry, record);
         if (operation != null) {
            if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.LOB_WRITE.code) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1061, new Object[]{record, operation});
            }

            this.realm.getMeasures().getReaderAcceptedRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAcceptedRollbackOperationsLobWrite().incrementAndGet();
            entry.getLobWrites().decrementAndGet();
            if (!entry.remove(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1206, new Object[]{record, entry, operation});
            }

            if (entry.isEmpty()) {
               this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
               this.transactions.removeTransaction(entry);
            }

            this.realm.getMeasures().getReaderTotalOperations().decrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().decrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsLobWrite().decrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsLobWrite().decrementAndGet();
         } else {
            this.realm.getMeasures().getReaderIgnoredRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderIgnoredRollbackOperationsLobWrite().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderAbandonedRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderAbandonedRollbackOperationsLobWrite().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional lobEraseRollbackOperation(LogMinerRecord record) {
      Operation operation = null;
      Transaction entry = this.transactions.discoverTransaction(record);
      this.realm.getMeasures().getReaderRollbackOperations().incrementAndGet();
      this.realm.getMeasures().getReaderRollbackOperationsLobErase().incrementAndGet();
      if (entry == null) {
         this.realm.getMeasures().getReaderDiscardedRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedRollbackOperationsLobErase().incrementAndGet();
      } else if (entry.getState() != TransactionState.EVICTED) {
         entry.setStep(TransactionStep.ROLLBACK);
         entry.setRollbackLandmark(record.getRow());
         this.transactions.updateTransaction(entry);
         operation = this.transactions.lookupOperation(entry, record);
         if (operation != null) {
            if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.LOB_ERASE.code) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1061, new Object[]{record, operation});
            }

            this.realm.getMeasures().getReaderAcceptedRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAcceptedRollbackOperationsLobErase().incrementAndGet();
            entry.getLobErases().decrementAndGet();
            if (!entry.remove(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1207, new Object[]{record, entry, operation});
            }

            if (entry.isEmpty()) {
               this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
               this.transactions.removeTransaction(entry);
            }

            this.realm.getMeasures().getReaderTotalOperations().decrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().decrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsLobErase().decrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsLobErase().decrementAndGet();
         } else {
            this.realm.getMeasures().getReaderIgnoredRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderIgnoredRollbackOperationsLobErase().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderAbandonedRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderAbandonedRollbackOperationsLobErase().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public Optional lobTrimRollbackOperation(LogMinerRecord record) {
      Operation operation = null;
      Transaction entry = this.transactions.discoverTransaction(record);
      this.realm.getMeasures().getReaderRollbackOperations().incrementAndGet();
      this.realm.getMeasures().getReaderRollbackOperationsLobTrim().incrementAndGet();
      if (entry == null) {
         this.realm.getMeasures().getReaderDiscardedRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderDiscardedRollbackOperationsLobTrim().incrementAndGet();
      } else if (entry.getState() != TransactionState.EVICTED) {
         entry.setStep(TransactionStep.ROLLBACK);
         entry.setRollbackLandmark(record.getRow());
         this.transactions.updateTransaction(entry);
         operation = this.transactions.lookupOperation(entry, record);
         if (operation != null) {
            if (operation.getRecord().getRow().getOperationCode() != DatabaseOperation.LOB_TRIM.code) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1061, new Object[]{record, operation});
            }

            this.realm.getMeasures().getReaderAcceptedRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderAcceptedRollbackOperationsLobTrim().incrementAndGet();
            entry.getLobTrims().decrementAndGet();
            if (!entry.remove(operation)) {
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1207, new Object[]{record, entry, operation});
            }

            if (entry.isEmpty()) {
               this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
               this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
               this.transactions.removeTransaction(entry);
            }

            this.realm.getMeasures().getReaderTotalOperations().decrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperations().decrementAndGet();
            this.realm.getMeasures().getReaderTotalOperationsLobTrim().decrementAndGet();
            this.realm.getMeasures().getReaderCurrentOperationsLobTrim().decrementAndGet();
         } else {
            this.realm.getMeasures().getReaderIgnoredRollbackOperations().incrementAndGet();
            this.realm.getMeasures().getReaderIgnoredRollbackOperationsLobTrim().incrementAndGet();
         }
      } else {
         this.realm.getMeasures().getReaderAbandonedRollbackOperations().incrementAndGet();
         this.realm.getMeasures().getReaderAbandonedRollbackOperationsLobTrim().incrementAndGet();
      }

      return Optional.ofNullable(operation);
   }

   public List expire() {
      List evictedTransactions = new LinkedList();
      if (this.handler.getTransactionRecordDatabaseInstant().get() != null) {
         this.transactions.addClockIndexes();
         AtomicReference transactionRecordDatabaseInstant = this.handler.getTransactionRecordDatabaseInstant();
         long recordDatabaseMilliseconds = ((LocalDateTime)transactionRecordDatabaseInstant.get()).toInstant(ZoneOffset.UTC).toEpochMilli();
         long operationSpan;
         ResultSet expiredTransactions;
         if (this.realm.getConfiguration().oracle.maxTransactionDuration > -1) {
            operationSpan = recordDatabaseMilliseconds - (long)this.realm.getConfiguration().oracle.maxTransactionDuration;
            expiredTransactions = this.transactions.expireByTransaction(operationSpan);
            expiredTransactions.forEach((transaction) -> {
               if (transaction.getState() != TransactionState.EVICTED) {
                  Level logLevel = transaction.isEmpty() ? Level.DEBUG : Level.INFO;
                  LogVault.log(LogVault.$eviction, logLevel, "Evicting transaction due to transaction timeout: Database Mark: {} - Transaction Database Mark: {} - Server Mark: {} - Transaction Server Mark: {} - Database Time: {} - Server Time: {} - Maximum Transaction Duration: {} - Transaction Span: {} - Transaction Size: {} - Transaction: {} - Record Mark: {} - Transaction Record Mark: {}", this.handler.getRecordDatabaseInstant(), this.handler.getTransactionRecordDatabaseInstant(), this.handler.getRecordServerInstant(), this.handler.getTransactionRecordServerInstant(), this.realm.getMeasures().getLatencyDatabaseCurrentInstant().get(), LocalDateTime.now(), this.realm.getConfiguration().oracle.maxTransactionDuration, operationSpan, transaction.size(), transaction.toString(), this.handler.getRecordDatabase().toString(), this.handler.getTransactionRecordDatabase().toString());
                  evictedTransactions.add(transaction);
                  this.evict(transaction, EvictionReason.TRANSACTION);
                  if (this.realm.getConfiguration().oracle.maxTransactionRetention == 0) {
                     this.destroy(transaction);
                  }
               } else {
                  this.destroy(transaction);
               }

            });
         }

         if (this.realm.getConfiguration().oracle.maxOperationsGap > -1) {
            operationSpan = recordDatabaseMilliseconds - (long)this.realm.getConfiguration().oracle.maxOperationsGap;
            expiredTransactions = this.transactions.expireByOperation(operationSpan);
            expiredTransactions.forEach((transaction) -> {
               if (transaction.getState() != TransactionState.EVICTED) {
                  Level logLevel = transaction.isEmpty() ? Level.DEBUG : Level.INFO;
                  LogVault.log(LogVault.$eviction, logLevel, "Evicting transaction due to operation timeout: Database Mark: {} - Transaction Database Mark: {} - Server Mark: {} - Transaction Server Mark: {} - Database Time: {} - Server Time: {} - Maximum Operation Gap: {} - Operation Span: {} - Transaction Size: {} - Transaction: {} - Record Mark: {} - Transaction Record Mark: {}", this.handler.getRecordDatabaseInstant(), this.handler.getTransactionRecordDatabaseInstant(), this.handler.getRecordServerInstant(), this.handler.getTransactionRecordServerInstant(), this.realm.getMeasures().getLatencyDatabaseCurrentInstant().get(), LocalDateTime.now(), this.realm.getConfiguration().oracle.maxOperationsGap, operationSpan, transaction.size(), transaction.toString(), this.handler.getRecordDatabase().toString(), this.handler.getTransactionRecordDatabase().toString());
                  evictedTransactions.add(transaction);
                  this.evict(transaction, EvictionReason.OPERATION);
                  if (this.realm.getConfiguration().oracle.maxTransactionRetention == 0) {
                     this.destroy(transaction);
                  }
               } else {
                  this.destroy(transaction);
               }

            });
         }

         this.transactions.removeClockIndexes();
      } else {
         LogVault.info("No time or change for last ingested record. Bypassing eviction until some record has been ingested.");
      }

      return evictedTransactions;
   }

   public void evict(Transaction transaction, EvictionReason reason) {
      LogVault.info((String)"Expiring transaction with reason {}: {} ", (Object)reason.name(), (Object)transaction.toString());
      this.realm.getMeasures().getReaderEvictedTransactions().incrementAndGet();
      this.realm.getMeasures().getReaderEvictedOperations().addAndGet(transaction.size());
      this.realm.getMeasures().getReaderEvictedOperationsInsert().addAndGet(transaction.getInserts().get());
      this.realm.getMeasures().getReaderEvictedOperationsUpdate().addAndGet(transaction.getUpdates().get());
      this.realm.getMeasures().getReaderEvictedOperationsDelete().addAndGet(transaction.getDeletes().get());
      this.realm.getMeasures().getReaderEvictedOperationsLobWrite().addAndGet(transaction.getLobWrites().get());
      this.realm.getMeasures().getReaderEvictedOperationsLobErase().addAndGet(transaction.getLobErases().get());
      this.realm.getMeasures().getReaderEvictedOperationsLobTrim().addAndGet(transaction.getLobTrims().get());
      if (reason == EvictionReason.TRANSACTION) {
         this.realm.getMeasures().getReaderEvictedTransactionsByTransaction().incrementAndGet();
         this.realm.getMeasures().getReaderEvictedOperationsByTransaction().addAndGet(transaction.size());
         this.realm.getMeasures().getReaderEvictedOperationsByTransactionInsert().addAndGet(transaction.getInserts().get());
         this.realm.getMeasures().getReaderEvictedOperationsByTransactionUpdate().addAndGet(transaction.getUpdates().get());
         this.realm.getMeasures().getReaderEvictedOperationsByTransactionDelete().addAndGet(transaction.getDeletes().get());
         this.realm.getMeasures().getReaderEvictedOperationsByTransactionLobWrite().addAndGet(transaction.getLobWrites().get());
         this.realm.getMeasures().getReaderEvictedOperationsByTransactionLobErase().addAndGet(transaction.getLobErases().get());
         this.realm.getMeasures().getReaderEvictedOperationsByTransactionLobTrim().addAndGet(transaction.getLobTrims().get());
      } else {
         this.realm.getMeasures().getReaderEvictedTransactionsByOperation().incrementAndGet();
         this.realm.getMeasures().getReaderEvictedOperationsByTransaction().addAndGet(transaction.size());
         this.realm.getMeasures().getReaderEvictedOperationsByOperationInsert().addAndGet(transaction.getInserts().get());
         this.realm.getMeasures().getReaderEvictedOperationsByOperationUpdate().addAndGet(transaction.getUpdates().get());
         this.realm.getMeasures().getReaderEvictedOperationsByOperationDelete().addAndGet(transaction.getDeletes().get());
         this.realm.getMeasures().getReaderEvictedOperationsByOperationLobWrite().addAndGet(transaction.getLobWrites().get());
         this.realm.getMeasures().getReaderEvictedOperationsByOperationLobErase().addAndGet(transaction.getLobErases().get());
         this.realm.getMeasures().getReaderEvictedOperationsByOperationLobTrim().addAndGet(transaction.getLobTrims().get());
      }

      this.realm.getMeasures().getReaderTotalTransactions().decrementAndGet();
      this.realm.getMeasures().getReaderCurrentTransactions().decrementAndGet();
      if (transaction.isEmpty()) {
         this.realm.getMeasures().getReaderTotalEmptyTransactions().decrementAndGet();
         this.realm.getMeasures().getReaderCurrentEmptyTransactions().decrementAndGet();
      } else {
         this.realm.getMeasures().getReaderTotalFilledTransactions().decrementAndGet();
         this.realm.getMeasures().getReaderCurrentFilledTransactions().decrementAndGet();
      }

      this.realm.getMeasures().getReaderTotalOperations().addAndGet(-transaction.size());
      this.realm.getMeasures().getReaderCurrentOperations().addAndGet(-transaction.size());
      this.realm.getMeasures().getReaderTotalOperationsInsert().addAndGet(-transaction.getInserts().get());
      this.realm.getMeasures().getReaderCurrentOperationsInsert().addAndGet(-transaction.getInserts().get());
      this.realm.getMeasures().getReaderTotalOperationsUpdate().addAndGet(-transaction.getUpdates().get());
      this.realm.getMeasures().getReaderCurrentOperationsUpdate().addAndGet(-transaction.getUpdates().get());
      this.realm.getMeasures().getReaderTotalOperationsDelete().addAndGet(-transaction.getDeletes().get());
      this.realm.getMeasures().getReaderCurrentOperationsDelete().addAndGet(-transaction.getDeletes().get());
      this.realm.getMeasures().getReaderTotalOperationsLobWrite().addAndGet(-transaction.getLobWrites().get());
      this.realm.getMeasures().getReaderCurrentOperationsLobWrite().addAndGet(-transaction.getLobWrites().get());
      this.realm.getMeasures().getReaderTotalOperationsLobErase().addAndGet(-transaction.getLobErases().get());
      this.realm.getMeasures().getReaderCurrentOperationsLobErase().addAndGet(-transaction.getLobErases().get());
      this.realm.getMeasures().getReaderTotalOperationsLobTrim().addAndGet(-transaction.getLobTrims().get());
      this.realm.getMeasures().getReaderCurrentOperationsLobTrim().addAndGet(-transaction.getLobTrims().get());
      transaction.evict(reason);
      this.transactions.evictTransaction(transaction);
   }

   public void destroy(Transaction transaction) {
      if (this.realm.getConfiguration().oracle.maxTransactionRetention > -1 && System.currentTimeMillis() - transaction.getEvictionMilliseconds() >= (long)this.realm.getConfiguration().oracle.maxTransactionRetention) {
         LogVault.info((String)"Destroying transaction evicted with reason {}: {} ", (Object)transaction.getEvictionReason().name(), (Object)transaction.toString());
         this.realm.getMeasures().getReaderDestroyedTransactions().incrementAndGet();
         this.realm.getMeasures().getReaderDestroyedOperations().addAndGet(transaction.evicted());
         this.realm.getMeasures().getReaderDestroyedOperationsInsert().addAndGet(transaction.getInserts().get());
         this.realm.getMeasures().getReaderDestroyedOperationsUpdate().addAndGet(transaction.getUpdates().get());
         this.realm.getMeasures().getReaderDestroyedOperationsDelete().addAndGet(transaction.getDeletes().get());
         this.realm.getMeasures().getReaderDestroyedOperationsLobWrite().addAndGet(transaction.getLobWrites().get());
         this.realm.getMeasures().getReaderDestroyedOperationsLobErase().addAndGet(transaction.getLobErases().get());
         this.realm.getMeasures().getReaderDestroyedOperationsLobTrim().addAndGet(transaction.getLobTrims().get());
         if (transaction.getEvictionReason() == EvictionReason.TRANSACTION) {
            this.realm.getMeasures().getReaderDestroyedTransactionsByTransaction().incrementAndGet();
            this.realm.getMeasures().getReaderDestroyedOperationsByTransaction().addAndGet(transaction.evicted());
            this.realm.getMeasures().getReaderDestroyedOperationsByTransactionInsert().addAndGet(transaction.getInserts().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByTransactionUpdate().addAndGet(transaction.getUpdates().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByTransactionDelete().addAndGet(transaction.getDeletes().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByTransactionLobWrite().addAndGet(transaction.getLobWrites().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByTransactionLobErase().addAndGet(transaction.getLobErases().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByTransactionLobTrim().addAndGet(transaction.getLobTrims().get());
         } else {
            this.realm.getMeasures().getReaderDestroyedTransactionsByOperation().incrementAndGet();
            this.realm.getMeasures().getReaderDestroyedOperationsByTransaction().addAndGet(transaction.evicted());
            this.realm.getMeasures().getReaderDestroyedOperationsByOperationInsert().addAndGet(transaction.getInserts().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByOperationUpdate().addAndGet(transaction.getUpdates().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByOperationDelete().addAndGet(transaction.getDeletes().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByOperationLobWrite().addAndGet(transaction.getLobWrites().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByOperationLobErase().addAndGet(transaction.getLobWrites().get());
            this.realm.getMeasures().getReaderDestroyedOperationsByOperationLobTrim().addAndGet(transaction.getLobWrites().get());
         }

         this.transactions.removeTransaction(transaction);
         this.transactions.destroyTransaction(transaction);
      }

   }

   private void dumpTransactions(OracleCDCOriginError error, LogMinerRecord record) {
      this.transactions.dumpTransactions(error, record);
   }

   private LogMinerMark getSessionLogMinerMark() {
      return this.handler.getLogMinerBase().getSessionLogMinerMark();
   }

   private LogMinerMark getPendingLogMinerMark() {
      return this.handler.getLogMinerBase().getPendingLogMinerMark();
   }

   private LogMinerMark getCurrentLogMinerMark() {
      return this.handler.getLogMinerBase().getCurrentLogMinerMark();
   }

   private void setCurrentLogMinerMark(LogMinerMark mark) {
      this.handler.getLogMinerBase().setCurrentLogMinerMark(mark);
   }
}
