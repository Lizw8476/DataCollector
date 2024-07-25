package com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.summary;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MiningPhase;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ResilienceStatus;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public class OracleCDCOriginMeasures {
   private Long lastSnapshot = null;
   private final AtomicReference pipelineInitialChange = new AtomicReference();
   private final AtomicReference serverTimeZoneId = new AtomicReference(null);
   private final AtomicReference serverTimeZone = new AtomicReference(null);
   private final AtomicReference serverRulesVersion = new AtomicReference(null);
   private final AtomicBoolean serverHonorsDST = new AtomicBoolean(false);
   private final AtomicReference databaseTimeZoneId = new AtomicReference(null);
   private final AtomicReference databaseTimeZone = new AtomicReference(null);
   private final AtomicReference databaseRulesVersion = new AtomicReference(null);
   private final AtomicBoolean databaseHonorsDST = new AtomicBoolean(false);
   private final AtomicReference rootDatabaseOracleCharacterSet = new AtomicReference(null);
   private final AtomicReference rootDatabaseOracleNationalCharacterSet = new AtomicReference(null);
   private final AtomicReference rootDatabaseJavaCharacterSet = new AtomicReference(null);
   private final AtomicReference rootDatabaseJavaNationalCharacterSet = new AtomicReference(null);
   private final AtomicReference ownerDatabaseOracleCharacterSet = new AtomicReference(null);
   private final AtomicReference ownerDatabaseOracleNationalCharacterSet = new AtomicReference(null);
   private final AtomicReference ownerDatabaseJavaCharacterSet = new AtomicReference(null);
   private final AtomicReference ownerDatabaseJavaNationalCharacterSet = new AtomicReference(null);
   private final AtomicReference serverCharacterSet = new AtomicReference(null);
   private final AtomicReference latencyDatabaseCurrentChange = new AtomicReference();
   private final AtomicReference latencyDatabaseCurrentInstant = new AtomicReference();
   private final AtomicReference latencyDatabaseAvailableChange = new AtomicReference();
   private final AtomicReference latencyDatabaseAvailableInstant = new AtomicReference();
   private final AtomicReference latencyServerCurrentChange = new AtomicReference();
   private final AtomicReference latencyServerCurrentInstant = new AtomicReference();
   private final AtomicLong delverRecordsInput = new AtomicLong(0L);
   private final AtomicLong delverRecordsOutput = new AtomicLong(0L);
   private final AtomicLong readerRecordsInput = new AtomicLong(0L);
   private final AtomicLong readerRecordsOutput = new AtomicLong(0L);
   private final AtomicLong mergerRecordsInput = new AtomicLong(0L);
   private final AtomicLong mergerRecordsOutput = new AtomicLong(0L);
   private final AtomicLong writerRecordsInput = new AtomicLong(0L);
   private final AtomicLong writerRecordsBuffer = new AtomicLong(0L);
   private final AtomicLong writerRecordsOutput = new AtomicLong(0L);
   private final AtomicLong writerBatchesBuffer = new AtomicLong(0L);
   private final AtomicLong writerBatchesOutput = new AtomicLong(0L);
   private final AtomicLong senderRecordsInput = new AtomicLong(0L);
   private final AtomicLong senderRecordsOutput = new AtomicLong(0L);
   private final AtomicLong senderBatchesInput = new AtomicLong(0L);
   private final AtomicLong senderBatchesOutput = new AtomicLong(0L);
   private final AtomicReference resilienceStatus;
   private final AtomicReference resilienceStart;
   private final AtomicReference phaseName;
   private final AtomicReference phaseStart;
   private final AtomicLong minedTables;
   private final AtomicLong minedColumns;
   private final AtomicLong minedPartitions;
   private final AtomicLong minedSubPartitions;
   private final AtomicLong minedTablesWithColumns;
   private final AtomicLong minedTablesWithoutColumns;
   private final AtomicLong minedTablesWithPrimaryKey;
   private final AtomicLong minedTablesWithoutPrimaryKey;
   private final AtomicLong minedTablesWithPartitions;
   private final AtomicLong minedTablesWithoutPartitions;
   private final AtomicLong minedTablesWithSubPartitions;
   private final AtomicLong minedTablesWithoutSubPartitions;
   private final AtomicReference sessionStartChange;
   private final AtomicReference sessionEndChange;
   private final AtomicReference sessionAnchoredChange;
   private final AtomicReference sessionAnchoredInstant;
   private final AtomicInteger logminerWindowFactor;
   private final AtomicReference logminerStartDate;
   private final AtomicReference logminerRequiredStartDate;
   private final AtomicReference logminerEndDate;
   private final AtomicReference logminerStartChange;
   private final AtomicReference logminerRequiredStartChange;
   private final AtomicReference logminerEndChange;
   private final AtomicReference logminerOptions;
   private final AtomicReference logminerInfo;
   private final AtomicReference logminerStatus;
   private final AtomicReference logminerContainer;
   private final AtomicReference logsList;
   private final AtomicLong delverDictionaryOperations;
   private final AtomicLong delverDataOperations;
   private final AtomicLong delverInsertOperations;
   private final AtomicLong delverUpdateOperations;
   private final AtomicLong delverDeleteOperations;
   private final AtomicLong delverLobWriteOperations;
   private final AtomicLong delverLobEraseOperations;
   private final AtomicLong delverLobTrimOperations;
   private final AtomicLong delverTransactionOperations;
   private final AtomicLong delverStartOperations;
   private final AtomicLong delverRollbackOperations;
   private final AtomicLong delverCommitOperations;
   private final AtomicLong delverInsertRollbackOperations;
   private final AtomicLong delverUpdateRollbackOperations;
   private final AtomicLong delverDeleteRollbackOperations;
   private final AtomicLong delverLobWriteRollbackOperations;
   private final AtomicLong delverLobEraseRollbackOperations;
   private final AtomicLong delverLobTrimRollbackOperations;
   private final AtomicLong delverDictionaryOperationGroups;
   private final AtomicLong delverDataOperationGroups;
   private final AtomicLong delverInsertOperationGroups;
   private final AtomicLong delverUpdateOperationGroups;
   private final AtomicLong delverDeleteOperationGroups;
   private final AtomicLong delverLobWriteOperationGroups;
   private final AtomicLong delverLobEraseOperationGroups;
   private final AtomicLong delverLobTrimOperationGroups;
   private final AtomicLong delverTransactionOperationGroups;
   private final AtomicLong delverStartOperationGroups;
   private final AtomicLong delverRollbackOperationGroups;
   private final AtomicLong delverCommitOperationGroups;
   private final AtomicLong delverInsertRollbackOperationGroups;
   private final AtomicLong delverUpdateRollbackOperationGroups;
   private final AtomicLong delverDeleteRollbackOperationGroups;
   private final AtomicLong delverLobWriteRollbackOperationGroups;
   private final AtomicLong delverLobEraseRollbackOperationGroups;
   private final AtomicLong delverLobTrimRollbackOperationGroups;
   private final AtomicLong readerTotalTransactions;
   private final AtomicLong readerTotalEmptyTransactions;
   private final AtomicLong readerTotalFilledTransactions;
   private final AtomicLong readerCurrentTransactions;
   private final AtomicLong readerCurrentEmptyTransactions;
   private final AtomicLong readerCurrentFilledTransactions;
   private final AtomicLong readerStartActions;
   private final AtomicLong readerRollbackActions;
   private final AtomicLong readerIgnoredRollbackActions;
   private final AtomicLong readerAcceptedRollbackActions;
   private final AtomicLong readerAbandonedRollbackActions;
   private final AtomicLong readerCommitActions;
   private final AtomicLong readerIgnoredCommitActions;
   private final AtomicLong readerAcceptedCommitActions;
   private final AtomicLong readerAbandonedCommitActions;
   private final AtomicLong readerEvictedTransactions;
   private final AtomicLong readerEvictedTransactionsByTransaction;
   private final AtomicLong readerEvictedTransactionsByOperation;
   private final AtomicLong readerDestroyedTransactions;
   private final AtomicLong readerDestroyedTransactionsByTransaction;
   private final AtomicLong readerDestroyedTransactionsByOperation;
   private final AtomicLong readerTotalOperations;
   private final AtomicLong readerTotalOperationsInsert;
   private final AtomicLong readerTotalOperationsUpdate;
   private final AtomicLong readerTotalOperationsDelete;
   private final AtomicLong readerTotalOperationsLobWrite;
   private final AtomicLong readerTotalOperationsLobErase;
   private final AtomicLong readerTotalOperationsLobTrim;
   private final AtomicLong readerCurrentOperations;
   private final AtomicLong readerCurrentOperationsInsert;
   private final AtomicLong readerCurrentOperationsUpdate;
   private final AtomicLong readerCurrentOperationsDelete;
   private final AtomicLong readerCurrentOperationsLobWrite;
   private final AtomicLong readerCurrentOperationsLobErase;
   private final AtomicLong readerCurrentOperationsLobTrim;
   private final AtomicLong readerDiscardedOperations;
   private final AtomicLong readerDiscardedOperationsInsert;
   private final AtomicLong readerDiscardedOperationsUpdate;
   private final AtomicLong readerDiscardedOperationsDelete;
   private final AtomicLong readerDiscardedOperationsLobWrite;
   private final AtomicLong readerDiscardedOperationsLobErase;
   private final AtomicLong readerDiscardedOperationsLobTrim;
   private final AtomicLong readerAbandonedOperations;
   private final AtomicLong readerAbandonedOperationsInsert;
   private final AtomicLong readerAbandonedOperationsUpdate;
   private final AtomicLong readerAbandonedOperationsDelete;
   private final AtomicLong readerAbandonedOperationsLobWrite;
   private final AtomicLong readerAbandonedOperationsLobErase;
   private final AtomicLong readerAbandonedOperationsLobTrim;
   private final AtomicLong readerRollbackOperations;
   private final AtomicLong readerRollbackOperationsInsert;
   private final AtomicLong readerRollbackOperationsUpdate;
   private final AtomicLong readerRollbackOperationsDelete;
   private final AtomicLong readerRollbackOperationsLobWrite;
   private final AtomicLong readerRollbackOperationsLobErase;
   private final AtomicLong readerRollbackOperationsLobTrim;
   private final AtomicLong readerIgnoredRollbackOperations;
   private final AtomicLong readerIgnoredRollbackOperationsInsert;
   private final AtomicLong readerIgnoredRollbackOperationsUpdate;
   private final AtomicLong readerIgnoredRollbackOperationsDelete;
   private final AtomicLong readerIgnoredRollbackOperationsLobWrite;
   private final AtomicLong readerIgnoredRollbackOperationsLobErase;
   private final AtomicLong readerIgnoredRollbackOperationsLobTrim;
   private final AtomicLong readerAcceptedRollbackOperations;
   private final AtomicLong readerAcceptedRollbackOperationsInsert;
   private final AtomicLong readerAcceptedRollbackOperationsUpdate;
   private final AtomicLong readerAcceptedRollbackOperationsDelete;
   private final AtomicLong readerAcceptedRollbackOperationsLobWrite;
   private final AtomicLong readerAcceptedRollbackOperationsLobErase;
   private final AtomicLong readerAcceptedRollbackOperationsLobTrim;
   private final AtomicLong readerDiscardedRollbackOperations;
   private final AtomicLong readerDiscardedRollbackOperationsInsert;
   private final AtomicLong readerDiscardedRollbackOperationsUpdate;
   private final AtomicLong readerDiscardedRollbackOperationsDelete;
   private final AtomicLong readerDiscardedRollbackOperationsLobWrite;
   private final AtomicLong readerDiscardedRollbackOperationsLobErase;
   private final AtomicLong readerDiscardedRollbackOperationsLobTrim;
   private final AtomicLong readerAbandonedRollbackOperations;
   private final AtomicLong readerAbandonedRollbackOperationsInsert;
   private final AtomicLong readerAbandonedRollbackOperationsUpdate;
   private final AtomicLong readerAbandonedRollbackOperationsDelete;
   private final AtomicLong readerAbandonedRollbackOperationsLobWrite;
   private final AtomicLong readerAbandonedRollbackOperationsLobErase;
   private final AtomicLong readerAbandonedRollbackOperationsLobTrim;
   private final AtomicLong readerEvictedOperations;
   private final AtomicLong readerEvictedOperationsInsert;
   private final AtomicLong readerEvictedOperationsUpdate;
   private final AtomicLong readerEvictedOperationsDelete;
   private final AtomicLong readerEvictedOperationsLobWrite;
   private final AtomicLong readerEvictedOperationsLobErase;
   private final AtomicLong readerEvictedOperationsLobTrim;
   private final AtomicLong readerEvictedOperationsByTransaction;
   private final AtomicLong readerEvictedOperationsByTransactionInsert;
   private final AtomicLong readerEvictedOperationsByTransactionUpdate;
   private final AtomicLong readerEvictedOperationsByTransactionDelete;
   private final AtomicLong readerEvictedOperationsByTransactionLobWrite;
   private final AtomicLong readerEvictedOperationsByTransactionLobErase;
   private final AtomicLong readerEvictedOperationsByTransactionLobTrim;
   private final AtomicLong readerEvictedOperationsByOperation;
   private final AtomicLong readerEvictedOperationsByOperationInsert;
   private final AtomicLong readerEvictedOperationsByOperationUpdate;
   private final AtomicLong readerEvictedOperationsByOperationDelete;
   private final AtomicLong readerEvictedOperationsByOperationLobWrite;
   private final AtomicLong readerEvictedOperationsByOperationLobErase;
   private final AtomicLong readerEvictedOperationsByOperationLobTrim;
   private final AtomicLong readerDestroyedOperations;
   private final AtomicLong readerDestroyedOperationsInsert;
   private final AtomicLong readerDestroyedOperationsUpdate;
   private final AtomicLong readerDestroyedOperationsDelete;
   private final AtomicLong readerDestroyedOperationsLobWrite;
   private final AtomicLong readerDestroyedOperationsLobErase;
   private final AtomicLong readerDestroyedOperationsLobTrim;
   private final AtomicLong readerDestroyedOperationsByTransaction;
   private final AtomicLong readerDestroyedOperationsByTransactionInsert;
   private final AtomicLong readerDestroyedOperationsByTransactionUpdate;
   private final AtomicLong readerDestroyedOperationsByTransactionDelete;
   private final AtomicLong readerDestroyedOperationsByTransactionLobWrite;
   private final AtomicLong readerDestroyedOperationsByTransactionLobErase;
   private final AtomicLong readerDestroyedOperationsByTransactionLobTrim;
   private final AtomicLong readerDestroyedOperationsByOperation;
   private final AtomicLong readerDestroyedOperationsByOperationInsert;
   private final AtomicLong readerDestroyedOperationsByOperationUpdate;
   private final AtomicLong readerDestroyedOperationsByOperationDelete;
   private final AtomicLong readerDestroyedOperationsByOperationLobWrite;
   private final AtomicLong readerDestroyedOperationsByOperationLobErase;
   private final AtomicLong readerDestroyedOperationsByOperationLobTrim;

   public OracleCDCOriginMeasures() {
      this.resilienceStatus = new AtomicReference(ResilienceStatus.HEALTHY);
      this.resilienceStart = new AtomicReference(LocalDateTime.now());
      this.phaseName = new AtomicReference(MiningPhase.LAUNCHING);
      this.phaseStart = new AtomicReference(LocalDateTime.now());
      this.minedTables = new AtomicLong(0L);
      this.minedColumns = new AtomicLong(0L);
      this.minedPartitions = new AtomicLong(0L);
      this.minedSubPartitions = new AtomicLong(0L);
      this.minedTablesWithColumns = new AtomicLong(0L);
      this.minedTablesWithoutColumns = new AtomicLong(0L);
      this.minedTablesWithPrimaryKey = new AtomicLong(0L);
      this.minedTablesWithoutPrimaryKey = new AtomicLong(0L);
      this.minedTablesWithPartitions = new AtomicLong(0L);
      this.minedTablesWithoutPartitions = new AtomicLong(0L);
      this.minedTablesWithSubPartitions = new AtomicLong(0L);
      this.minedTablesWithoutSubPartitions = new AtomicLong(0L);
      this.sessionStartChange = new AtomicReference();
      this.sessionEndChange = new AtomicReference();
      this.sessionAnchoredChange = new AtomicReference();
      this.sessionAnchoredInstant = new AtomicReference();
      this.logminerWindowFactor = new AtomicInteger(1);
      this.logminerStartDate = new AtomicReference();
      this.logminerRequiredStartDate = new AtomicReference();
      this.logminerEndDate = new AtomicReference();
      this.logminerStartChange = new AtomicReference();
      this.logminerRequiredStartChange = new AtomicReference();
      this.logminerEndChange = new AtomicReference();
      this.logminerOptions = new AtomicReference();
      this.logminerInfo = new AtomicReference();
      this.logminerStatus = new AtomicReference();
      this.logminerContainer = new AtomicReference();
      this.logsList = new AtomicReference();
      this.delverDictionaryOperations = new AtomicLong(0L);
      this.delverDataOperations = new AtomicLong(0L);
      this.delverInsertOperations = new AtomicLong(0L);
      this.delverUpdateOperations = new AtomicLong(0L);
      this.delverDeleteOperations = new AtomicLong(0L);
      this.delverLobWriteOperations = new AtomicLong(0L);
      this.delverLobEraseOperations = new AtomicLong(0L);
      this.delverLobTrimOperations = new AtomicLong(0L);
      this.delverTransactionOperations = new AtomicLong(0L);
      this.delverStartOperations = new AtomicLong(0L);
      this.delverRollbackOperations = new AtomicLong(0L);
      this.delverCommitOperations = new AtomicLong(0L);
      this.delverInsertRollbackOperations = new AtomicLong(0L);
      this.delverUpdateRollbackOperations = new AtomicLong(0L);
      this.delverDeleteRollbackOperations = new AtomicLong(0L);
      this.delverLobWriteRollbackOperations = new AtomicLong(0L);
      this.delverLobEraseRollbackOperations = new AtomicLong(0L);
      this.delverLobTrimRollbackOperations = new AtomicLong(0L);
      this.delverDictionaryOperationGroups = new AtomicLong(0L);
      this.delverDataOperationGroups = new AtomicLong(0L);
      this.delverInsertOperationGroups = new AtomicLong(0L);
      this.delverUpdateOperationGroups = new AtomicLong(0L);
      this.delverDeleteOperationGroups = new AtomicLong(0L);
      this.delverLobWriteOperationGroups = new AtomicLong(0L);
      this.delverLobEraseOperationGroups = new AtomicLong(0L);
      this.delverLobTrimOperationGroups = new AtomicLong(0L);
      this.delverTransactionOperationGroups = new AtomicLong(0L);
      this.delverStartOperationGroups = new AtomicLong(0L);
      this.delverRollbackOperationGroups = new AtomicLong(0L);
      this.delverCommitOperationGroups = new AtomicLong(0L);
      this.delverInsertRollbackOperationGroups = new AtomicLong(0L);
      this.delverUpdateRollbackOperationGroups = new AtomicLong(0L);
      this.delverDeleteRollbackOperationGroups = new AtomicLong(0L);
      this.delverLobWriteRollbackOperationGroups = new AtomicLong(0L);
      this.delverLobEraseRollbackOperationGroups = new AtomicLong(0L);
      this.delverLobTrimRollbackOperationGroups = new AtomicLong(0L);
      this.readerTotalTransactions = new AtomicLong(0L);
      this.readerTotalEmptyTransactions = new AtomicLong(0L);
      this.readerTotalFilledTransactions = new AtomicLong(0L);
      this.readerCurrentTransactions = new AtomicLong(0L);
      this.readerCurrentEmptyTransactions = new AtomicLong(0L);
      this.readerCurrentFilledTransactions = new AtomicLong(0L);
      this.readerStartActions = new AtomicLong(0L);
      this.readerRollbackActions = new AtomicLong(0L);
      this.readerIgnoredRollbackActions = new AtomicLong(0L);
      this.readerAcceptedRollbackActions = new AtomicLong(0L);
      this.readerAbandonedRollbackActions = new AtomicLong(0L);
      this.readerCommitActions = new AtomicLong(0L);
      this.readerIgnoredCommitActions = new AtomicLong(0L);
      this.readerAcceptedCommitActions = new AtomicLong(0L);
      this.readerAbandonedCommitActions = new AtomicLong(0L);
      this.readerEvictedTransactions = new AtomicLong(0L);
      this.readerEvictedTransactionsByTransaction = new AtomicLong(0L);
      this.readerEvictedTransactionsByOperation = new AtomicLong(0L);
      this.readerDestroyedTransactions = new AtomicLong(0L);
      this.readerDestroyedTransactionsByTransaction = new AtomicLong(0L);
      this.readerDestroyedTransactionsByOperation = new AtomicLong(0L);
      this.readerTotalOperations = new AtomicLong(0L);
      this.readerTotalOperationsInsert = new AtomicLong(0L);
      this.readerTotalOperationsUpdate = new AtomicLong(0L);
      this.readerTotalOperationsDelete = new AtomicLong(0L);
      this.readerTotalOperationsLobWrite = new AtomicLong(0L);
      this.readerTotalOperationsLobErase = new AtomicLong(0L);
      this.readerTotalOperationsLobTrim = new AtomicLong(0L);
      this.readerCurrentOperations = new AtomicLong(0L);
      this.readerCurrentOperationsInsert = new AtomicLong(0L);
      this.readerCurrentOperationsUpdate = new AtomicLong(0L);
      this.readerCurrentOperationsDelete = new AtomicLong(0L);
      this.readerCurrentOperationsLobWrite = new AtomicLong(0L);
      this.readerCurrentOperationsLobErase = new AtomicLong(0L);
      this.readerCurrentOperationsLobTrim = new AtomicLong(0L);
      this.readerDiscardedOperations = new AtomicLong(0L);
      this.readerDiscardedOperationsInsert = new AtomicLong(0L);
      this.readerDiscardedOperationsUpdate = new AtomicLong(0L);
      this.readerDiscardedOperationsDelete = new AtomicLong(0L);
      this.readerDiscardedOperationsLobWrite = new AtomicLong(0L);
      this.readerDiscardedOperationsLobErase = new AtomicLong(0L);
      this.readerDiscardedOperationsLobTrim = new AtomicLong(0L);
      this.readerAbandonedOperations = new AtomicLong(0L);
      this.readerAbandonedOperationsInsert = new AtomicLong(0L);
      this.readerAbandonedOperationsUpdate = new AtomicLong(0L);
      this.readerAbandonedOperationsDelete = new AtomicLong(0L);
      this.readerAbandonedOperationsLobWrite = new AtomicLong(0L);
      this.readerAbandonedOperationsLobErase = new AtomicLong(0L);
      this.readerAbandonedOperationsLobTrim = new AtomicLong(0L);
      this.readerRollbackOperations = new AtomicLong(0L);
      this.readerRollbackOperationsInsert = new AtomicLong(0L);
      this.readerRollbackOperationsUpdate = new AtomicLong(0L);
      this.readerRollbackOperationsDelete = new AtomicLong(0L);
      this.readerRollbackOperationsLobWrite = new AtomicLong(0L);
      this.readerRollbackOperationsLobErase = new AtomicLong(0L);
      this.readerRollbackOperationsLobTrim = new AtomicLong(0L);
      this.readerIgnoredRollbackOperations = new AtomicLong(0L);
      this.readerIgnoredRollbackOperationsInsert = new AtomicLong(0L);
      this.readerIgnoredRollbackOperationsUpdate = new AtomicLong(0L);
      this.readerIgnoredRollbackOperationsDelete = new AtomicLong(0L);
      this.readerIgnoredRollbackOperationsLobWrite = new AtomicLong(0L);
      this.readerIgnoredRollbackOperationsLobErase = new AtomicLong(0L);
      this.readerIgnoredRollbackOperationsLobTrim = new AtomicLong(0L);
      this.readerAcceptedRollbackOperations = new AtomicLong(0L);
      this.readerAcceptedRollbackOperationsInsert = new AtomicLong(0L);
      this.readerAcceptedRollbackOperationsUpdate = new AtomicLong(0L);
      this.readerAcceptedRollbackOperationsDelete = new AtomicLong(0L);
      this.readerAcceptedRollbackOperationsLobWrite = new AtomicLong(0L);
      this.readerAcceptedRollbackOperationsLobErase = new AtomicLong(0L);
      this.readerAcceptedRollbackOperationsLobTrim = new AtomicLong(0L);
      this.readerDiscardedRollbackOperations = new AtomicLong(0L);
      this.readerDiscardedRollbackOperationsInsert = new AtomicLong(0L);
      this.readerDiscardedRollbackOperationsUpdate = new AtomicLong(0L);
      this.readerDiscardedRollbackOperationsDelete = new AtomicLong(0L);
      this.readerDiscardedRollbackOperationsLobWrite = new AtomicLong(0L);
      this.readerDiscardedRollbackOperationsLobErase = new AtomicLong(0L);
      this.readerDiscardedRollbackOperationsLobTrim = new AtomicLong(0L);
      this.readerAbandonedRollbackOperations = new AtomicLong(0L);
      this.readerAbandonedRollbackOperationsInsert = new AtomicLong(0L);
      this.readerAbandonedRollbackOperationsUpdate = new AtomicLong(0L);
      this.readerAbandonedRollbackOperationsDelete = new AtomicLong(0L);
      this.readerAbandonedRollbackOperationsLobWrite = new AtomicLong(0L);
      this.readerAbandonedRollbackOperationsLobErase = new AtomicLong(0L);
      this.readerAbandonedRollbackOperationsLobTrim = new AtomicLong(0L);
      this.readerEvictedOperations = new AtomicLong(0L);
      this.readerEvictedOperationsInsert = new AtomicLong(0L);
      this.readerEvictedOperationsUpdate = new AtomicLong(0L);
      this.readerEvictedOperationsDelete = new AtomicLong(0L);
      this.readerEvictedOperationsLobWrite = new AtomicLong(0L);
      this.readerEvictedOperationsLobErase = new AtomicLong(0L);
      this.readerEvictedOperationsLobTrim = new AtomicLong(0L);
      this.readerEvictedOperationsByTransaction = new AtomicLong(0L);
      this.readerEvictedOperationsByTransactionInsert = new AtomicLong(0L);
      this.readerEvictedOperationsByTransactionUpdate = new AtomicLong(0L);
      this.readerEvictedOperationsByTransactionDelete = new AtomicLong(0L);
      this.readerEvictedOperationsByTransactionLobWrite = new AtomicLong(0L);
      this.readerEvictedOperationsByTransactionLobErase = new AtomicLong(0L);
      this.readerEvictedOperationsByTransactionLobTrim = new AtomicLong(0L);
      this.readerEvictedOperationsByOperation = new AtomicLong(0L);
      this.readerEvictedOperationsByOperationInsert = new AtomicLong(0L);
      this.readerEvictedOperationsByOperationUpdate = new AtomicLong(0L);
      this.readerEvictedOperationsByOperationDelete = new AtomicLong(0L);
      this.readerEvictedOperationsByOperationLobWrite = new AtomicLong(0L);
      this.readerEvictedOperationsByOperationLobErase = new AtomicLong(0L);
      this.readerEvictedOperationsByOperationLobTrim = new AtomicLong(0L);
      this.readerDestroyedOperations = new AtomicLong(0L);
      this.readerDestroyedOperationsInsert = new AtomicLong(0L);
      this.readerDestroyedOperationsUpdate = new AtomicLong(0L);
      this.readerDestroyedOperationsDelete = new AtomicLong(0L);
      this.readerDestroyedOperationsLobWrite = new AtomicLong(0L);
      this.readerDestroyedOperationsLobErase = new AtomicLong(0L);
      this.readerDestroyedOperationsLobTrim = new AtomicLong(0L);
      this.readerDestroyedOperationsByTransaction = new AtomicLong(0L);
      this.readerDestroyedOperationsByTransactionInsert = new AtomicLong(0L);
      this.readerDestroyedOperationsByTransactionUpdate = new AtomicLong(0L);
      this.readerDestroyedOperationsByTransactionDelete = new AtomicLong(0L);
      this.readerDestroyedOperationsByTransactionLobWrite = new AtomicLong(0L);
      this.readerDestroyedOperationsByTransactionLobErase = new AtomicLong(0L);
      this.readerDestroyedOperationsByTransactionLobTrim = new AtomicLong(0L);
      this.readerDestroyedOperationsByOperation = new AtomicLong(0L);
      this.readerDestroyedOperationsByOperationInsert = new AtomicLong(0L);
      this.readerDestroyedOperationsByOperationUpdate = new AtomicLong(0L);
      this.readerDestroyedOperationsByOperationDelete = new AtomicLong(0L);
      this.readerDestroyedOperationsByOperationLobWrite = new AtomicLong(0L);
      this.readerDestroyedOperationsByOperationLobErase = new AtomicLong(0L);
      this.readerDestroyedOperationsByOperationLobTrim = new AtomicLong(0L);
      this.initialize();
   }

   public void initialize() {
   }

   public Long getLastSnapshot() {
      return this.lastSnapshot;
   }

   public void setLastSnapshot(Long lastSnapshot) {
      this.lastSnapshot = lastSnapshot;
   }

   public AtomicReference getPipelineInitialChange() {
      return this.pipelineInitialChange;
   }

   public AtomicReference getServerTimeZoneId() {
      return this.serverTimeZoneId;
   }

   public AtomicReference getServerTimeZone() {
      return this.serverTimeZone;
   }

   public AtomicReference getServerRulesVersion() {
      return this.serverRulesVersion;
   }

   public AtomicBoolean getServerHonorsDST() {
      return this.serverHonorsDST;
   }

   public AtomicReference getDatabaseTimeZoneId() {
      return this.databaseTimeZoneId;
   }

   public AtomicReference getDatabaseTimeZone() {
      return this.databaseTimeZone;
   }

   public AtomicReference getDatabaseRulesVersion() {
      return this.databaseRulesVersion;
   }

   public AtomicBoolean getDatabaseHonorsDST() {
      return this.databaseHonorsDST;
   }

   public AtomicReference getRootDatabaseOracleCharacterSet() {
      return this.rootDatabaseOracleCharacterSet;
   }

   public AtomicReference getRootDatabaseOracleNationalCharacterSet() {
      return this.rootDatabaseOracleNationalCharacterSet;
   }

   public AtomicReference getRootDatabaseJavaCharacterSet() {
      return this.rootDatabaseJavaCharacterSet;
   }

   public AtomicReference getRootDatabaseJavaNationalCharacterSet() {
      return this.rootDatabaseJavaNationalCharacterSet;
   }

   public AtomicReference getOwnerDatabaseOracleCharacterSet() {
      return this.ownerDatabaseOracleCharacterSet;
   }

   public AtomicReference getOwnerDatabaseOracleNationalCharacterSet() {
      return this.ownerDatabaseOracleNationalCharacterSet;
   }

   public AtomicReference getOwnerDatabaseJavaCharacterSet() {
      return this.ownerDatabaseJavaCharacterSet;
   }

   public AtomicReference getOwnerDatabaseJavaNationalCharacterSet() {
      return this.ownerDatabaseJavaNationalCharacterSet;
   }

   public AtomicReference getServerCharacterSet() {
      return this.serverCharacterSet;
   }

   public AtomicReference getLatencyDatabaseCurrentChange() {
      return this.latencyDatabaseCurrentChange;
   }

   public AtomicReference getLatencyDatabaseCurrentInstant() {
      return this.latencyDatabaseCurrentInstant;
   }

   public AtomicReference getLatencyDatabaseAvailableChange() {
      return this.latencyDatabaseAvailableChange;
   }

   public AtomicReference getLatencyDatabaseAvailableInstant() {
      return this.latencyDatabaseAvailableInstant;
   }

   public AtomicReference getLatencyServerCurrentChange() {
      return this.latencyServerCurrentChange;
   }

   public AtomicReference getLatencyServerCurrentInstant() {
      return this.latencyServerCurrentInstant;
   }

   public AtomicLong getDelverRecordsInput() {
      return this.delverRecordsInput;
   }

   public AtomicLong getDelverRecordsOutput() {
      return this.delverRecordsOutput;
   }

   public AtomicLong getReaderRecordsInput() {
      return this.readerRecordsInput;
   }

   public AtomicLong getReaderRecordsOutput() {
      return this.readerRecordsOutput;
   }

   public AtomicLong getMergerRecordsInput() {
      return this.mergerRecordsInput;
   }

   public AtomicLong getMergerRecordsOutput() {
      return this.mergerRecordsOutput;
   }

   public AtomicLong getWriterRecordsInput() {
      return this.writerRecordsInput;
   }

   public AtomicLong getWriterRecordsBuffer() {
      return this.writerRecordsBuffer;
   }

   public AtomicLong getWriterRecordsOutput() {
      return this.writerRecordsOutput;
   }

   public AtomicLong getWriterBatchesBuffer() {
      return this.writerBatchesBuffer;
   }

   public AtomicLong getWriterBatchesOutput() {
      return this.writerBatchesOutput;
   }

   public AtomicLong getSenderRecordsInput() {
      return this.senderRecordsInput;
   }

   public AtomicLong getSenderRecordsOutput() {
      return this.senderRecordsOutput;
   }

   public AtomicLong getSenderBatchesInput() {
      return this.senderBatchesInput;
   }

   public AtomicLong getSenderBatchesOutput() {
      return this.senderBatchesOutput;
   }

   public AtomicReference getResilienceStatus() {
      return this.resilienceStatus;
   }

   public AtomicReference getResilienceStart() {
      return this.resilienceStart;
   }

   public AtomicReference getPhaseName() {
      return this.phaseName;
   }

   public AtomicReference getPhaseStart() {
      return this.phaseStart;
   }

   public AtomicLong getMinedTables() {
      return this.minedTables;
   }

   public AtomicLong getMinedColumns() {
      return this.minedColumns;
   }

   public AtomicLong getMinedPartitions() {
      return this.minedPartitions;
   }

   public AtomicLong getMinedSubPartitions() {
      return this.minedSubPartitions;
   }

   public AtomicLong getMinedTablesWithColumns() {
      return this.minedTablesWithColumns;
   }

   public AtomicLong getMinedTablesWithoutColumns() {
      return this.minedTablesWithoutColumns;
   }

   public AtomicLong getMinedTablesWithPrimaryKey() {
      return this.minedTablesWithPrimaryKey;
   }

   public AtomicLong getMinedTablesWithoutPrimaryKey() {
      return this.minedTablesWithoutPrimaryKey;
   }

   public AtomicLong getMinedTablesWithPartitions() {
      return this.minedTablesWithPartitions;
   }

   public AtomicLong getMinedTablesWithoutPartitions() {
      return this.minedTablesWithoutPartitions;
   }

   public AtomicLong getMinedTablesWithSubPartitions() {
      return this.minedTablesWithSubPartitions;
   }

   public AtomicLong getMinedTablesWithoutSubPartitions() {
      return this.minedTablesWithoutSubPartitions;
   }

   public AtomicReference getSessionStartChange() {
      return this.sessionStartChange;
   }

   public AtomicReference getSessionEndChange() {
      return this.sessionEndChange;
   }

   public AtomicReference getSessionAnchoredChange() {
      return this.sessionAnchoredChange;
   }

   public AtomicReference getSessionAnchoredInstant() {
      return this.sessionAnchoredInstant;
   }

   public AtomicInteger getLogminerWindowFactor() {
      return this.logminerWindowFactor;
   }

   public AtomicReference getLogminerStartDate() {
      return this.logminerStartDate;
   }

   public AtomicReference getLogminerRequiredStartDate() {
      return this.logminerRequiredStartDate;
   }

   public AtomicReference getLogminerEndDate() {
      return this.logminerEndDate;
   }

   public AtomicReference getLogminerStartChange() {
      return this.logminerStartChange;
   }

   public AtomicReference getLogminerRequiredStartChange() {
      return this.logminerRequiredStartChange;
   }

   public AtomicReference getLogminerEndChange() {
      return this.logminerEndChange;
   }

   public AtomicReference getLogminerOptions() {
      return this.logminerOptions;
   }

   public AtomicReference getLogminerInfo() {
      return this.logminerInfo;
   }

   public AtomicReference getLogminerStatus() {
      return this.logminerStatus;
   }

   public AtomicReference getLogminerContainer() {
      return this.logminerContainer;
   }

   public AtomicReference getLogsList() {
      return this.logsList;
   }

   public AtomicLong getDelverDictionaryOperations() {
      return this.delverDictionaryOperations;
   }

   public AtomicLong getDelverDataOperations() {
      return this.delverDataOperations;
   }

   public AtomicLong getDelverInsertOperations() {
      return this.delverInsertOperations;
   }

   public AtomicLong getDelverUpdateOperations() {
      return this.delverUpdateOperations;
   }

   public AtomicLong getDelverDeleteOperations() {
      return this.delverDeleteOperations;
   }

   public AtomicLong getDelverLobWriteOperations() {
      return this.delverLobWriteOperations;
   }

   public AtomicLong getDelverLobEraseOperations() {
      return this.delverLobEraseOperations;
   }

   public AtomicLong getDelverLobTrimOperations() {
      return this.delverLobTrimOperations;
   }

   public AtomicLong getDelverTransactionOperations() {
      return this.delverTransactionOperations;
   }

   public AtomicLong getDelverStartOperations() {
      return this.delverStartOperations;
   }

   public AtomicLong getDelverRollbackOperations() {
      return this.delverRollbackOperations;
   }

   public AtomicLong getDelverCommitOperations() {
      return this.delverCommitOperations;
   }

   public AtomicLong getDelverInsertRollbackOperations() {
      return this.delverInsertRollbackOperations;
   }

   public AtomicLong getDelverUpdateRollbackOperations() {
      return this.delverUpdateRollbackOperations;
   }

   public AtomicLong getDelverDeleteRollbackOperations() {
      return this.delverDeleteRollbackOperations;
   }

   public AtomicLong getDelverLobWriteRollbackOperations() {
      return this.delverLobWriteRollbackOperations;
   }

   public AtomicLong getDelverLobEraseRollbackOperations() {
      return this.delverLobEraseRollbackOperations;
   }

   public AtomicLong getDelverLobTrimRollbackOperations() {
      return this.delverLobTrimRollbackOperations;
   }

   public AtomicLong getDelverDictionaryOperationGroups() {
      return this.delverDictionaryOperationGroups;
   }

   public AtomicLong getDelverDataOperationGroups() {
      return this.delverDataOperationGroups;
   }

   public AtomicLong getDelverInsertOperationGroups() {
      return this.delverInsertOperationGroups;
   }

   public AtomicLong getDelverUpdateOperationGroups() {
      return this.delverUpdateOperationGroups;
   }

   public AtomicLong getDelverDeleteOperationGroups() {
      return this.delverDeleteOperationGroups;
   }

   public AtomicLong getDelverLobWriteOperationGroups() {
      return this.delverLobWriteOperationGroups;
   }

   public AtomicLong getDelverLobEraseOperationGroups() {
      return this.delverLobEraseOperationGroups;
   }

   public AtomicLong getDelverLobTrimOperationGroups() {
      return this.delverLobTrimOperationGroups;
   }

   public AtomicLong getDelverTransactionOperationGroups() {
      return this.delverTransactionOperationGroups;
   }

   public AtomicLong getDelverStartOperationGroups() {
      return this.delverStartOperationGroups;
   }

   public AtomicLong getDelverRollbackOperationGroups() {
      return this.delverRollbackOperationGroups;
   }

   public AtomicLong getDelverCommitOperationGroups() {
      return this.delverCommitOperationGroups;
   }

   public AtomicLong getDelverInsertRollbackOperationGroups() {
      return this.delverInsertRollbackOperationGroups;
   }

   public AtomicLong getDelverUpdateRollbackOperationGroups() {
      return this.delverUpdateRollbackOperationGroups;
   }

   public AtomicLong getDelverDeleteRollbackOperationGroups() {
      return this.delverDeleteRollbackOperationGroups;
   }

   public AtomicLong getDelverLobWriteRollbackOperationGroups() {
      return this.delverLobWriteRollbackOperationGroups;
   }

   public AtomicLong getDelverLobEraseRollbackOperationGroups() {
      return this.delverLobEraseRollbackOperationGroups;
   }

   public AtomicLong getDelverLobTrimRollbackOperationGroups() {
      return this.delverLobTrimRollbackOperationGroups;
   }

   public AtomicLong getReaderTotalTransactions() {
      return this.readerTotalTransactions;
   }

   public AtomicLong getReaderTotalEmptyTransactions() {
      return this.readerTotalEmptyTransactions;
   }

   public AtomicLong getReaderTotalFilledTransactions() {
      return this.readerTotalFilledTransactions;
   }

   public AtomicLong getReaderCurrentTransactions() {
      return this.readerCurrentTransactions;
   }

   public AtomicLong getReaderCurrentEmptyTransactions() {
      return this.readerCurrentEmptyTransactions;
   }

   public AtomicLong getReaderCurrentFilledTransactions() {
      return this.readerCurrentFilledTransactions;
   }

   public AtomicLong getReaderStartActions() {
      return this.readerStartActions;
   }

   public AtomicLong getReaderRollbackActions() {
      return this.readerRollbackActions;
   }

   public AtomicLong getReaderIgnoredRollbackActions() {
      return this.readerIgnoredRollbackActions;
   }

   public AtomicLong getReaderAcceptedRollbackActions() {
      return this.readerAcceptedRollbackActions;
   }

   public AtomicLong getReaderAbandonedRollbackActions() {
      return this.readerAbandonedRollbackActions;
   }

   public AtomicLong getReaderCommitActions() {
      return this.readerCommitActions;
   }

   public AtomicLong getReaderIgnoredCommitActions() {
      return this.readerIgnoredCommitActions;
   }

   public AtomicLong getReaderAcceptedCommitActions() {
      return this.readerAcceptedCommitActions;
   }

   public AtomicLong getReaderAbandonedCommitActions() {
      return this.readerAbandonedCommitActions;
   }

   public AtomicLong getReaderEvictedTransactions() {
      return this.readerEvictedTransactions;
   }

   public AtomicLong getReaderEvictedTransactionsByTransaction() {
      return this.readerEvictedTransactionsByTransaction;
   }

   public AtomicLong getReaderEvictedTransactionsByOperation() {
      return this.readerEvictedTransactionsByOperation;
   }

   public AtomicLong getReaderDestroyedTransactions() {
      return this.readerDestroyedTransactions;
   }

   public AtomicLong getReaderDestroyedTransactionsByTransaction() {
      return this.readerDestroyedTransactionsByTransaction;
   }

   public AtomicLong getReaderDestroyedTransactionsByOperation() {
      return this.readerDestroyedTransactionsByOperation;
   }

   public AtomicLong getReaderTotalOperations() {
      return this.readerTotalOperations;
   }

   public AtomicLong getReaderTotalOperationsInsert() {
      return this.readerTotalOperationsInsert;
   }

   public AtomicLong getReaderTotalOperationsUpdate() {
      return this.readerTotalOperationsUpdate;
   }

   public AtomicLong getReaderTotalOperationsDelete() {
      return this.readerTotalOperationsDelete;
   }

   public AtomicLong getReaderTotalOperationsLobWrite() {
      return this.readerTotalOperationsLobWrite;
   }

   public AtomicLong getReaderTotalOperationsLobErase() {
      return this.readerTotalOperationsLobErase;
   }

   public AtomicLong getReaderTotalOperationsLobTrim() {
      return this.readerTotalOperationsLobTrim;
   }

   public AtomicLong getReaderCurrentOperations() {
      return this.readerCurrentOperations;
   }

   public AtomicLong getReaderCurrentOperationsInsert() {
      return this.readerCurrentOperationsInsert;
   }

   public AtomicLong getReaderCurrentOperationsUpdate() {
      return this.readerCurrentOperationsUpdate;
   }

   public AtomicLong getReaderCurrentOperationsDelete() {
      return this.readerCurrentOperationsDelete;
   }

   public AtomicLong getReaderCurrentOperationsLobWrite() {
      return this.readerCurrentOperationsLobWrite;
   }

   public AtomicLong getReaderCurrentOperationsLobErase() {
      return this.readerCurrentOperationsLobErase;
   }

   public AtomicLong getReaderCurrentOperationsLobTrim() {
      return this.readerCurrentOperationsLobTrim;
   }

   public AtomicLong getReaderDiscardedOperations() {
      return this.readerDiscardedOperations;
   }

   public AtomicLong getReaderDiscardedOperationsInsert() {
      return this.readerDiscardedOperationsInsert;
   }

   public AtomicLong getReaderDiscardedOperationsUpdate() {
      return this.readerDiscardedOperationsUpdate;
   }

   public AtomicLong getReaderDiscardedOperationsDelete() {
      return this.readerDiscardedOperationsDelete;
   }

   public AtomicLong getReaderDiscardedOperationsLobWrite() {
      return this.readerDiscardedOperationsLobWrite;
   }

   public AtomicLong getReaderDiscardedOperationsLobErase() {
      return this.readerDiscardedOperationsLobErase;
   }

   public AtomicLong getReaderDiscardedOperationsLobTrim() {
      return this.readerDiscardedOperationsLobTrim;
   }

   public AtomicLong getReaderAbandonedOperations() {
      return this.readerAbandonedOperations;
   }

   public AtomicLong getReaderAbandonedOperationsInsert() {
      return this.readerAbandonedOperationsInsert;
   }

   public AtomicLong getReaderAbandonedOperationsUpdate() {
      return this.readerAbandonedOperationsUpdate;
   }

   public AtomicLong getReaderAbandonedOperationsLobWrite() {
      return this.readerAbandonedOperationsLobWrite;
   }

   public AtomicLong getReaderAbandonedOperationsLobErase() {
      return this.readerAbandonedOperationsLobErase;
   }

   public AtomicLong getReaderAbandonedOperationsLobTrim() {
      return this.readerAbandonedOperationsLobTrim;
   }

   public AtomicLong getReaderAbandonedOperationsDelete() {
      return this.readerAbandonedOperationsDelete;
   }

   public AtomicLong getReaderRollbackOperations() {
      return this.readerRollbackOperations;
   }

   public AtomicLong getReaderRollbackOperationsInsert() {
      return this.readerRollbackOperationsInsert;
   }

   public AtomicLong getReaderRollbackOperationsUpdate() {
      return this.readerRollbackOperationsUpdate;
   }

   public AtomicLong getReaderRollbackOperationsDelete() {
      return this.readerRollbackOperationsDelete;
   }

   public AtomicLong getReaderRollbackOperationsLobWrite() {
      return this.readerRollbackOperationsLobWrite;
   }

   public AtomicLong getReaderRollbackOperationsLobErase() {
      return this.readerRollbackOperationsLobErase;
   }

   public AtomicLong getReaderRollbackOperationsLobTrim() {
      return this.readerRollbackOperationsLobTrim;
   }

   public AtomicLong getReaderIgnoredRollbackOperations() {
      return this.readerIgnoredRollbackOperations;
   }

   public AtomicLong getReaderIgnoredRollbackOperationsInsert() {
      return this.readerIgnoredRollbackOperationsInsert;
   }

   public AtomicLong getReaderIgnoredRollbackOperationsUpdate() {
      return this.readerIgnoredRollbackOperationsUpdate;
   }

   public AtomicLong getReaderIgnoredRollbackOperationsDelete() {
      return this.readerIgnoredRollbackOperationsDelete;
   }

   public AtomicLong getReaderIgnoredRollbackOperationsLobWrite() {
      return this.readerIgnoredRollbackOperationsLobWrite;
   }

   public AtomicLong getReaderIgnoredRollbackOperationsLobErase() {
      return this.readerIgnoredRollbackOperationsLobErase;
   }

   public AtomicLong getReaderIgnoredRollbackOperationsLobTrim() {
      return this.readerIgnoredRollbackOperationsLobTrim;
   }

   public AtomicLong getReaderAcceptedRollbackOperations() {
      return this.readerAcceptedRollbackOperations;
   }

   public AtomicLong getReaderAcceptedRollbackOperationsInsert() {
      return this.readerAcceptedRollbackOperationsInsert;
   }

   public AtomicLong getReaderAcceptedRollbackOperationsUpdate() {
      return this.readerAcceptedRollbackOperationsUpdate;
   }

   public AtomicLong getReaderAcceptedRollbackOperationsDelete() {
      return this.readerAcceptedRollbackOperationsDelete;
   }

   public AtomicLong getReaderAcceptedRollbackOperationsLobWrite() {
      return this.readerAcceptedRollbackOperationsLobWrite;
   }

   public AtomicLong getReaderAcceptedRollbackOperationsLobErase() {
      return this.readerAcceptedRollbackOperationsLobErase;
   }

   public AtomicLong getReaderAcceptedRollbackOperationsLobTrim() {
      return this.readerAcceptedRollbackOperationsLobTrim;
   }

   public AtomicLong getReaderDiscardedRollbackOperations() {
      return this.readerDiscardedRollbackOperations;
   }

   public AtomicLong getReaderDiscardedRollbackOperationsInsert() {
      return this.readerDiscardedRollbackOperationsInsert;
   }

   public AtomicLong getReaderDiscardedRollbackOperationsUpdate() {
      return this.readerDiscardedRollbackOperationsUpdate;
   }

   public AtomicLong getReaderDiscardedRollbackOperationsDelete() {
      return this.readerDiscardedRollbackOperationsDelete;
   }

   public AtomicLong getReaderDiscardedRollbackOperationsLobWrite() {
      return this.readerDiscardedRollbackOperationsLobWrite;
   }

   public AtomicLong getReaderDiscardedRollbackOperationsLobErase() {
      return this.readerDiscardedRollbackOperationsLobErase;
   }

   public AtomicLong getReaderDiscardedRollbackOperationsLobTrim() {
      return this.readerDiscardedRollbackOperationsLobTrim;
   }

   public AtomicLong getReaderAbandonedRollbackOperations() {
      return this.readerAbandonedRollbackOperations;
   }

   public AtomicLong getReaderAbandonedRollbackOperationsInsert() {
      return this.readerAbandonedRollbackOperationsInsert;
   }

   public AtomicLong getReaderAbandonedRollbackOperationsUpdate() {
      return this.readerAbandonedRollbackOperationsUpdate;
   }

   public AtomicLong getReaderAbandonedRollbackOperationsDelete() {
      return this.readerAbandonedRollbackOperationsDelete;
   }

   public AtomicLong getReaderAbandonedRollbackOperationsLobWrite() {
      return this.readerAbandonedRollbackOperationsLobWrite;
   }

   public AtomicLong getReaderAbandonedRollbackOperationsLobErase() {
      return this.readerAbandonedRollbackOperationsLobErase;
   }

   public AtomicLong getReaderAbandonedRollbackOperationsLobTrim() {
      return this.readerAbandonedRollbackOperationsLobTrim;
   }

   public AtomicLong getReaderEvictedOperations() {
      return this.readerEvictedOperations;
   }

   public AtomicLong getReaderEvictedOperationsInsert() {
      return this.readerEvictedOperationsInsert;
   }

   public AtomicLong getReaderEvictedOperationsUpdate() {
      return this.readerEvictedOperationsUpdate;
   }

   public AtomicLong getReaderEvictedOperationsDelete() {
      return this.readerEvictedOperationsDelete;
   }

   public AtomicLong getReaderEvictedOperationsLobWrite() {
      return this.readerEvictedOperationsLobWrite;
   }

   public AtomicLong getReaderEvictedOperationsLobErase() {
      return this.readerEvictedOperationsLobErase;
   }

   public AtomicLong getReaderEvictedOperationsLobTrim() {
      return this.readerEvictedOperationsLobTrim;
   }

   public AtomicLong getReaderEvictedOperationsByTransaction() {
      return this.readerEvictedOperationsByTransaction;
   }

   public AtomicLong getReaderEvictedOperationsByTransactionInsert() {
      return this.readerEvictedOperationsByTransactionInsert;
   }

   public AtomicLong getReaderEvictedOperationsByTransactionUpdate() {
      return this.readerEvictedOperationsByTransactionUpdate;
   }

   public AtomicLong getReaderEvictedOperationsByTransactionDelete() {
      return this.readerEvictedOperationsByTransactionDelete;
   }

   public AtomicLong getReaderEvictedOperationsByTransactionLobWrite() {
      return this.readerEvictedOperationsByTransactionLobWrite;
   }

   public AtomicLong getReaderEvictedOperationsByTransactionLobErase() {
      return this.readerEvictedOperationsByTransactionLobErase;
   }

   public AtomicLong getReaderEvictedOperationsByTransactionLobTrim() {
      return this.readerEvictedOperationsByTransactionLobTrim;
   }

   public AtomicLong getReaderEvictedOperationsByOperation() {
      return this.readerEvictedOperationsByOperation;
   }

   public AtomicLong getReaderEvictedOperationsByOperationInsert() {
      return this.readerEvictedOperationsByOperationInsert;
   }

   public AtomicLong getReaderEvictedOperationsByOperationUpdate() {
      return this.readerEvictedOperationsByOperationUpdate;
   }

   public AtomicLong getReaderEvictedOperationsByOperationDelete() {
      return this.readerEvictedOperationsByOperationDelete;
   }

   public AtomicLong getReaderEvictedOperationsByOperationLobWrite() {
      return this.readerEvictedOperationsByOperationLobWrite;
   }

   public AtomicLong getReaderEvictedOperationsByOperationLobErase() {
      return this.readerEvictedOperationsByOperationLobErase;
   }

   public AtomicLong getReaderEvictedOperationsByOperationLobTrim() {
      return this.readerEvictedOperationsByOperationLobTrim;
   }

   public AtomicLong getReaderDestroyedOperations() {
      return this.readerDestroyedOperations;
   }

   public AtomicLong getReaderDestroyedOperationsInsert() {
      return this.readerDestroyedOperationsInsert;
   }

   public AtomicLong getReaderDestroyedOperationsUpdate() {
      return this.readerDestroyedOperationsUpdate;
   }

   public AtomicLong getReaderDestroyedOperationsDelete() {
      return this.readerDestroyedOperationsDelete;
   }

   public AtomicLong getReaderDestroyedOperationsLobWrite() {
      return this.readerDestroyedOperationsLobWrite;
   }

   public AtomicLong getReaderDestroyedOperationsLobErase() {
      return this.readerDestroyedOperationsLobErase;
   }

   public AtomicLong getReaderDestroyedOperationsLobTrim() {
      return this.readerDestroyedOperationsLobTrim;
   }

   public AtomicLong getReaderDestroyedOperationsByTransaction() {
      return this.readerDestroyedOperationsByTransaction;
   }

   public AtomicLong getReaderDestroyedOperationsByTransactionInsert() {
      return this.readerDestroyedOperationsByTransactionInsert;
   }

   public AtomicLong getReaderDestroyedOperationsByTransactionUpdate() {
      return this.readerDestroyedOperationsByTransactionUpdate;
   }

   public AtomicLong getReaderDestroyedOperationsByTransactionDelete() {
      return this.readerDestroyedOperationsByTransactionDelete;
   }

   public AtomicLong getReaderDestroyedOperationsByTransactionLobWrite() {
      return this.readerDestroyedOperationsByTransactionLobWrite;
   }

   public AtomicLong getReaderDestroyedOperationsByTransactionLobErase() {
      return this.readerDestroyedOperationsByTransactionLobErase;
   }

   public AtomicLong getReaderDestroyedOperationsByTransactionLobTrim() {
      return this.readerDestroyedOperationsByTransactionLobTrim;
   }

   public AtomicLong getReaderDestroyedOperationsByOperation() {
      return this.readerDestroyedOperationsByOperation;
   }

   public AtomicLong getReaderDestroyedOperationsByOperationInsert() {
      return this.readerDestroyedOperationsByOperationInsert;
   }

   public AtomicLong getReaderDestroyedOperationsByOperationUpdate() {
      return this.readerDestroyedOperationsByOperationUpdate;
   }

   public AtomicLong getReaderDestroyedOperationsByOperationDelete() {
      return this.readerDestroyedOperationsByOperationDelete;
   }

   public AtomicLong getReaderDestroyedOperationsByOperationLobWrite() {
      return this.readerDestroyedOperationsByOperationLobWrite;
   }

   public AtomicLong getReaderDestroyedOperationsByOperationLobErase() {
      return this.readerDestroyedOperationsByOperationLobErase;
   }

   public AtomicLong getReaderDestroyedOperationsByOperationLobTrim() {
      return this.readerDestroyedOperationsByOperationLobTrim;
   }
}
