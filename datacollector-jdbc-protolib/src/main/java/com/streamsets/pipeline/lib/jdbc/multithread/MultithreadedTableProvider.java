package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import com.google.common.collect.Sets;
import com.google.common.collect.SortedSetMultimap;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.table.PartitioningMode;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.SortedSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MultithreadedTableProvider {
   private static final Logger LOG = LoggerFactory.getLogger(MultithreadedTableProvider.class);
   private Map<String, TableContext>  tableContextMap;
   private final Multimap remainingSchemasToTableContexts = HashMultimap.create();
   private final Multimap<String, TableContext> completedSchemasToTableContexts = HashMultimap.create();
   private final LinkedList<TableRuntimeContext> sharedAvailableTablesList;
   private final Set<TableContext> tablesWithNoMoreData;
   private Map<Integer, Integer> threadNumToMaxTableSlots;
   private final int numThreads;
   private final BatchTableStrategy batchTableStrategy;
   private final TableMaxOffsetValueUpdater tableMaxOffsetValueUpdater;
   private Queue sortedTableOrder;
   private final ThreadLocal ownedTablesQueue = ThreadLocal.withInitial(LinkedList::new);
   private final ThreadLocal lastOwnedPartition = new ThreadLocal();
   private final ConcurrentMap maxPartitionWithDataPerTable = Maps.newConcurrentMap();
   private final SortedSetMultimap activeRuntimeContexts = TableRuntimeContext.buildSortedPartitionMap();
   private final Object partitionStateLock;
   private final Set<TableRuntimeContext>  removedPartitions;
   private volatile boolean isNoMoreDataEventGeneratedAlready;

   public MultithreadedTableProvider(Map tableContextMap, Queue sortedTableOrder, Map threadNumToMaxTableSlots, int numThreads, BatchTableStrategy batchTableStrategy, TableMaxOffsetValueUpdater tableMaxOffsetValueUpdater) {
      this.partitionStateLock = this.activeRuntimeContexts;
      this.removedPartitions = Sets.newConcurrentHashSet();
      this.isNoMoreDataEventGeneratedAlready = false;
      this.tableContextMap = new ConcurrentHashMap(tableContextMap);
      this.initializeRemainingSchemasToTableContexts();
      this.numThreads = numThreads;
      this.batchTableStrategy = batchTableStrategy;
      this.tableMaxOffsetValueUpdater = tableMaxOffsetValueUpdater;
      Map tableNameToOrder = new HashMap();
      int order = 1;
      Iterator var9 = sortedTableOrder.iterator();

      while(var9.hasNext()) {
         String tableName = (String)var9.next();
         tableNameToOrder.put(tableName, order++);
      }

      this.sharedAvailableTablesList = new LinkedList();
      this.sortedTableOrder = new ArrayDeque(sortedTableOrder);
      this.generateInitialPartitionsInSharedQueue(false, null, null);
      this.tablesWithNoMoreData = Sets.newConcurrentHashSet();
      this.threadNumToMaxTableSlots = threadNumToMaxTableSlots;
   }

   private void initializeRemainingSchemasToTableContexts() {
      Iterator var1 = this.tableContextMap.values().iterator();

      while(var1.hasNext()) {
         TableContext tableContext = (TableContext)var1.next();
         this.remainingSchemasToTableContexts.put(tableContext.getSchema(), tableContext);
      }

      this.completedSchemasToTableContexts.clear();
   }

   public void setTableContextMap(Map tableContextMap, Queue sortedTableOrder) {
      if (!tableContextMap.equals(this.tableContextMap)) {
         this.tableContextMap = new ConcurrentHashMap(tableContextMap);
         Map tableNameToOrder = new HashMap();
         int order = 1;
         Iterator var5 = sortedTableOrder.iterator();

         while(var5.hasNext()) {
            String tableName = (String)var5.next();
            tableNameToOrder.put(tableName, order++);
         }

         this.sortedTableOrder = new ArrayDeque(sortedTableOrder);
         this.generateInitialPartitionsInSharedQueue(false, null, null);
      }

   }

   public Set initializeFromV1Offsets(Map offsets) throws StageException {
      LOG.info("Upgrading offsets from v1 to v2; logging current offsets now");
      offsets.forEach((t, v) -> {
         LOG.info("{} -> {}", t, v);
      });
      Set offsetKeysToRemove = new HashSet();
      SortedSetMultimap v1Offsets = TableRuntimeContext.initializeAndUpgradeFromV1Offsets(this.tableContextMap, offsets, offsetKeysToRemove);
      this.generateInitialPartitionsInSharedQueue(true, v1Offsets, null);
      this.initializeMaxPartitionWithDataPerTable(offsets);
      return offsetKeysToRemove;
   }

   public void initializeFromV2Offsets(Map offsets, Map newCommitOffsets) throws StageException {
      Set excludeTables = new HashSet();
      SortedSetMultimap v2Offsets = TableRuntimeContext.buildPartitionsFromStoredV2Offsets(this.tableContextMap, offsets, excludeTables, newCommitOffsets);
      this.handlePartitioningTurnedOffOrOn(v2Offsets);
      this.generateInitialPartitionsInSharedQueue(true, v2Offsets, excludeTables);
      this.initializeMaxPartitionWithDataPerTable(newCommitOffsets);
   }

   private void handlePartitioningTurnedOffOrOn(SortedSetMultimap reconstructedPartitions) {
      Iterator var2 = reconstructedPartitions.keySet().iterator();

      while(true) {
         TableRuntimeContext lastPartition;
         TableContext sourceTableContext;
         boolean partitioningTurnedOff;
         boolean partitioningTurnedOn;
         do {
            if (!var2.hasNext()) {
               return;
            }

            TableContext tableContext = (TableContext)var2.next();
            SortedSet partitions = reconstructedPartitions.get(tableContext);
            lastPartition = (TableRuntimeContext)partitions.last();
            sourceTableContext = lastPartition.getSourceTableContext();
            Utils.checkState(sourceTableContext.equals(tableContext), String.format("Source table context for %s should match TableContext map key of %s", lastPartition.getDescription(), tableContext.getQualifiedName()));
            partitioningTurnedOff = lastPartition.isPartitioned() && sourceTableContext.getPartitioningMode() == PartitioningMode.DISABLED;
            partitioningTurnedOn = !lastPartition.isPartitioned() && sourceTableContext.isPartitionable() && sourceTableContext.getPartitioningMode() != PartitioningMode.DISABLED;
         } while(!partitioningTurnedOff && !partitioningTurnedOn);

         Map<String, String> nextStartingOffsets = new HashMap();
         Map<String, String> nextMaxOffsets = new HashMap();
         int newPartitionSequence = lastPartition.getPartitionSequence() > 0 ? lastPartition.getPartitionSequence() + 1 : 1;
         if (partitioningTurnedOff) {
            LOG.info("Table {} has switched from partitioned to non-partitioned; partition sequence {} will be the last (with no max offsets)", sourceTableContext.getQualifiedName(), newPartitionSequence);
            TableRuntimeContext finalLastPartition2 = lastPartition;
            lastPartition.getPartitionOffsetStart().forEach((col, off) -> {
               String basedOnStartOffset = finalLastPartition2.generateNextPartitionOffset(col, off);
               nextStartingOffsets.put(col, basedOnStartOffset);
            });
         } else if (partitioningTurnedOn) {
            TableRuntimeContext finalLastPartition = lastPartition;
            lastPartition.getPartitionOffsetStart().forEach((col, off) -> {
               String basedOnStoredOffset = (String) finalLastPartition.getInitialStoredOffsets().get(col);
               nextStartingOffsets.put(col, basedOnStoredOffset);
            });
            TableRuntimeContext finalLastPartition1 = lastPartition;
            nextStartingOffsets.forEach((col, off) -> {
               nextMaxOffsets.put(col, finalLastPartition1.generateNextPartitionOffset(col, off));
            });
            if (!reconstructedPartitions.remove(sourceTableContext, lastPartition)) {
               throw new IllegalStateException(String.format("Failed to remove partition %s for table %s in switching partitioning from off to on", lastPartition.getDescription(), sourceTableContext.getQualifiedName()));
            }

            LOG.info("Table {} has switched from non-partitioned to partitioned; using last stored offsets as the starting offsets for the new partition {}", sourceTableContext.getQualifiedName(), newPartitionSequence);
         }

         TableRuntimeContext nextPartition = new TableRuntimeContext(sourceTableContext, lastPartition.isUsingNonIncrementalLoad(), lastPartition.isPartitioned() && !partitioningTurnedOff || partitioningTurnedOn, newPartitionSequence, nextStartingOffsets, nextMaxOffsets);
         reconstructedPartitions.put(sourceTableContext, nextPartition);
      }
   }

   @VisibleForTesting
   void generateInitialPartitionsInSharedQueue(boolean fromStoredOffsets, Multimap reconstructedPartitions, Set excludeTables) {
      this.sharedAvailableTablesList.clear();
      this.activeRuntimeContexts.clear();
      Iterator var4 = this.sortedTableOrder.iterator();

      while(true) {
         while(var4.hasNext()) {
            String qualifiedTableName = (String)var4.next();
            TableContext tableContext = (TableContext)this.tableContextMap.get(qualifiedTableName);
            if (excludeTables != null && excludeTables.contains(tableContext)) {
               LOG.debug("Not adding table {} to table provider since it was excluded", qualifiedTableName);
               this.tablesWithNoMoreData.add(tableContext);
               this.remainingSchemasToTableContexts.remove(tableContext.getSchema(), tableContext);
               this.completedSchemasToTableContexts.put(tableContext.getSchema(), tableContext);
            } else {
               Collection partitions = null;
               if (fromStoredOffsets) {
                  partitions = reconstructedPartitions.get(tableContext);
               }

               if (partitions == null || ((Collection)partitions).isEmpty()) {
                  partitions = Collections.singletonList(TableRuntimeContext.createInitialPartition(tableContext));
               }

               LinkedList var10001 = this.sharedAvailableTablesList;
               Objects.requireNonNull(var10001);
               ((Collection)partitions).forEach(var10001::add);
               this.activeRuntimeContexts.putAll(tableContext, (Iterable)partitions);
            }
         }

         return;
      }
   }

   @VisibleForTesting
   void initializeMaxPartitionWithDataPerTable(Map offsets) {
      Map maxWithData = new HashMap();
      Iterator var3 = this.activeRuntimeContexts.keySet().iterator();

      label44:
      while(var3.hasNext()) {
         TableContext table = (TableContext)var3.next();
         SortedSet partitions = this.activeRuntimeContexts.get(table);
         TableRuntimeContext firstPartition = (TableRuntimeContext)partitions.first();
         if (firstPartition.isPartitioned()) {
            maxWithData.put(table, firstPartition.getPartitionSequence() - 1);
         }

         Iterator var7 = partitions.iterator();

         while(true) {
            TableRuntimeContext partition;
            do {
               if (!var7.hasNext()) {
                  continue label44;
               }

               partition = (TableRuntimeContext)var7.next();
            } while(!offsets.containsKey(partition.getOffsetKey()));

            Map storedOffsets = OffsetQueryUtil.getColumnsToOffsetMapFromOffsetFormat((String)offsets.get(partition.getOffsetKey()));
            Map startOffsets = partition.getPartitionOffsetStart();
            Iterator var11 = storedOffsets.entrySet().iterator();

            while(var11.hasNext()) {
               Map.Entry storedOffsetEntry = (Map.Entry)var11.next();
               String offsetCol = (String)storedOffsetEntry.getKey();
               String storedOffsetVal = (String)storedOffsetEntry.getValue();
               if (startOffsets.get(offsetCol) != null && !((String)startOffsets.get(offsetCol)).equals(storedOffsetVal) && maxWithData.containsKey(table)) {
                  int partitionSequence = partition.getPartitionSequence();
                  if ((Integer)maxWithData.get(table) < partitionSequence) {
                     maxWithData.put(table, partitionSequence);
                  }
               }
            }
         }
      }

      this.maxPartitionWithDataPerTable.putAll(maxWithData);
   }

   @VisibleForTesting
   Deque<TableRuntimeContext> getOwnedTablesQueue() {
      return (Deque)this.ownedTablesQueue.get();
   }

   @VisibleForTesting
   TableRuntimeContext getLastOwnedPartition() {
      return (TableRuntimeContext)this.lastOwnedPartition.get();
   }

   private String getCurrentThreadName() {
      return Thread.currentThread().getName();
   }

   @VisibleForTesting
   Multimap getRemainingSchemasToTableContexts() {
      return this.remainingSchemasToTableContexts;
   }

   public Multimap getCompletedSchemasToTableContexts() {
      return this.completedSchemasToTableContexts;
   }

   @VisibleForTesting
   void offerToOwnedTablesQueue(TableRuntimeContext acquiredTableName, int threadNumber) {
      this.getOwnedTablesQueue().offerLast(acquiredTableName);
      if (LOG.isTraceEnabled()) {
         LOG.trace("Thread '{}' has acquired table '{}'", this.getCurrentThreadName(), acquiredTableName.getDescription());
      }

   }

   @VisibleForTesting
   void acquireTableAsNeeded(int threadNumber) throws InterruptedException {
      if (!this.getOwnedTablesQueue().isEmpty() && this.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES) {
         this.circleOffAllOwnedTablePartitionsToEnd();
         if (!this.sharedAvailableTablesList.isEmpty() && (Integer)this.threadNumToMaxTableSlots.get(threadNumber) > this.getOwnedTablesQueue().size()) {
            this.acquirePartition();
         }
      } else if (this.getOwnedTablesQueue().isEmpty()) {
         TableRuntimeContext head = (TableRuntimeContext)this.sharedAvailableTablesList.pollFirst();
         if (head != null) {
            this.offerToOwnedTablesQueue(head, threadNumber);
         }
      }

      this.partitionFirstSharedQueueItemIfNeeded();
   }

   private void circleOffAllOwnedTablePartitionsToEnd() {
      TableRuntimeContext lastOwnedPartition = this.getLastOwnedPartition();
      TableContext lastOwnedTable = lastOwnedPartition.getSourceTableContext();
      TableRuntimeContext first = (TableRuntimeContext)this.sharedAvailableTablesList.peekFirst();
      TableRuntimeContext current = first;

      while(current != null && current.getSourceTableContext().equals(lastOwnedTable) && !current.equals(lastOwnedPartition)) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("Moving partition {} to end of shared queue to comply with BatchTableStrategy of {}", current.getDescription(), this.batchTableStrategy.getLabel());
         }

         TableRuntimeContext toMove = (TableRuntimeContext)this.sharedAvailableTablesList.pollFirst();
         this.sharedAvailableTablesList.add(toMove);
         current = (TableRuntimeContext)this.sharedAvailableTablesList.peekFirst();
         if (current == first) {
            break;
         }
      }

   }

   private void acquirePartition() {
      TableRuntimeContext lastOwnedPartition = this.getLastOwnedPartition();
      boolean added = false;
      TableRuntimeContext last = (TableRuntimeContext)this.sharedAvailableTablesList.peekLast();
      TableRuntimeContext current = (TableRuntimeContext)this.sharedAvailableTablesList.pollFirst();

      while(true) {
         TableContext candidate = current.getSourceTableContext();
         if (!added && !this.tablesWithNoMoreData.contains(current.getSourceTableContext()) && this.getOwnedTablesQueue().stream().map((ot) -> {
            return ot.getSourceTableContext();
         }).noneMatch((ot) -> {
            return ot == candidate;
         })) {
            if (lastOwnedPartition == this.getOwnedTablesQueue().peekLast()) {
               this.getOwnedTablesQueue().offerFirst(current);
            } else {
               this.getOwnedTablesQueue().offerLast(current);
            }

            added = true;
         } else {
            this.sharedAvailableTablesList.offerLast(current);
         }

         if (current == last) {
            return;
         }

         current = (TableRuntimeContext)this.sharedAvailableTablesList.pollFirst();
      }
   }

   @VisibleForTesting
   void partitionFirstSharedQueueItemIfNeeded() {
      TableRuntimeContext headPartition = (TableRuntimeContext)this.getOwnedTablesQueue().peek();
      if (headPartition != null) {
         synchronized(this.partitionStateLock) {
            this.keepPartitioningIfNeeded(headPartition);
         }
      } else if (LOG.isTraceEnabled()) {
         LOG.trace("No item at head of shared partition queue");
      }

   }

   @VisibleForTesting
   void keepPartitioningIfNeeded(TableRuntimeContext partition) {
      TableRuntimeContext current = partition;

      while(current != null && this.isNewPartitionAllowed(current)) {
         TableRuntimeContext newPartition = this.createNextPartition(current);
         if (newPartition != null) {
            if (this.whetherLastOffsetExceeded(current.getSourceTableContext().getOffsetColumnToEndOffset(), newPartition.getPartitionOffsetStart(), partition.getSourceTableContext().getColumnToType())) {
               LOG.info("New partition cannot be added to shared queue as the starting offset of this partition is exceeding the last offset value: {}", newPartition.getDescription());
               current = null;
               break;
            }

            LOG.info("Adding new partition to shared queue: {}", newPartition.getDescription());
            this.activeRuntimeContexts.put(newPartition.getSourceTableContext(), newPartition);
            if (!this.sharedAvailableTablesList.add(newPartition)) {
               return;
            }

            current = newPartition;
         } else {
            current = null;
         }
      }

   }

   public boolean whetherLastOffsetExceeded(Map lastOffset, Map newPartitionOffsetStart, Map columnNameToType) {
      Iterator var4 = lastOffset.entrySet().iterator();

      Map.Entry kvEntry;
      do {
         if (!var4.hasNext()) {
            return false;
         }

         kvEntry = (Map.Entry)var4.next();
      } while(!newPartitionOffsetStart.containsKey(kvEntry.getKey()) || !JdbcUtil.checkIfFirstOffsetExceedsSecond((String)newPartitionOffsetStart.get(kvEntry.getKey()), (String)kvEntry.getValue(), (Integer)columnNameToType.get(kvEntry.getKey())));

      return true;
   }

   @VisibleForTesting
   boolean isNewPartitionAllowed(TableRuntimeContext partition) {
      TableContext tableContext = partition.getSourceTableContext();
      if (!partition.isPartitioned() && (tableContext.getPartitioningMode() == PartitioningMode.DISABLED || !tableContext.isPartitionable())) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("Cannot create new partition for ({}) because it is not partitionable, and the underlying table isnot partitionable, or it has been disabled", partition.getDescription());
         }

         return false;
      } else if (this.tablesWithNoMoreData.contains(tableContext)) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("Cannot create new partition for ({}) because the table has already been marked exhausted in this iteration", partition.getDescription());
         }

         return false;
      } else {
         boolean maxOffsetValuesPassed = TableContextUtil.allOffsetsBeyondMaxValues(tableContext, partition.getPartitionOffsetStart());
         int maxPartitionWithData = this.getMaxPartitionWithData(tableContext);
         if (maxOffsetValuesPassed && partition.getPartitionSequence() - maxPartitionWithData > this.maxNumActivePartitions(tableContext)) {
            if (LOG.isDebugEnabled()) {
               LOG.debug("Cannot create new partition for ({}) because there has been no data seen since partition {}", partition.getDescription(), maxPartitionWithData);
            }

            return false;
         } else {
            SortedSet runtimeContexts = this.activeRuntimeContexts.get(tableContext);
            int maxNumActivePartitions = this.maxNumActivePartitions(tableContext);
            if (maxOffsetValuesPassed && runtimeContexts.size() >= maxNumActivePartitions) {
               if (LOG.isDebugEnabled()) {
                  LOG.debug("Cannot create new partition for ({}) because the table has already reached the maximum allowed number of active partitions ({})", partition.getDescription(), maxNumActivePartitions);
               }

               return false;
            } else if (runtimeContexts.size() > 0 && !((TableRuntimeContext)runtimeContexts.last()).equals(partition)) {
               if (LOG.isDebugEnabled()) {
                  LOG.debug("Can only create new partition for ({}) if it is the last currently active partition for the table", partition.getDescription());
               }

               return false;
            } else {
               return true;
            }
         }
      }
   }

   @VisibleForTesting
   int getMaxPartitionWithData(TableContext tableContext) {
      Integer maxPartitionWithDataObj = (Integer)this.maxPartitionWithDataPerTable.get(tableContext);
      return maxPartitionWithDataObj != null ? maxPartitionWithDataObj : 0;
   }

   @VisibleForTesting
   int maxNumActivePartitions(TableContext tableContext) {
      return tableContext.getMaxNumActivePartitions() > 0 ? tableContext.getMaxNumActivePartitions() : this.numThreads * 2;
   }

   @VisibleForTesting
   boolean removePartitionIfNeeded(TableRuntimeContext partition) {
      TableContext sourceTableContext = partition.getSourceTableContext();
      synchronized(this.partitionStateLock) {
         boolean tableExhausted = false;
         SortedSet activeContexts = this.activeRuntimeContexts.get(sourceTableContext);
         Iterator activeContextIter = activeContexts.iterator();
         int numActivePartitions = 0;

         for(int positionsFromEnd = activeContexts.size(); activeContextIter.hasNext(); --positionsFromEnd) {
            TableRuntimeContext thisPartition = (TableRuntimeContext)activeContextIter.next();
            if (thisPartition.equals(partition)) {
               int maxPartitionWithData = this.getMaxPartitionWithData(partition.getSourceTableContext());
               this.tableMaxOffsetValueUpdater.updateMaxOffsetsForTable(sourceTableContext);
               boolean lastPartition = numActivePartitions == 0 && (partition.getPartitionSequence() - maxPartitionWithData >= this.maxNumActivePartitions(sourceTableContext) - 1 && TableContextUtil.allOffsetsBeyondMaxValues(sourceTableContext, partition.getPartitionOffsetStart()) || !this.whetherLastOffsetExceeded(sourceTableContext.getOffsetColumnToEndOffset(), partition.getPartitionOffsetStart(), partition.getSourceTableContext().getColumnToType()));
               if (!activeContextIter.hasNext() && thisPartition.isMarkedNoMoreData() && (!partition.isPartitioned() || lastPartition)) {
                  tableExhausted = true;
               }
               break;
            }

            if (thisPartition.isMarkedNoMoreData() && activeContextIter.hasNext()) {
               if (positionsFromEnd > this.maxNumActivePartitions(sourceTableContext) || thisPartition.getPartitionSequence() < this.getMaxPartitionWithData(thisPartition.getSourceTableContext())) {
                  activeContextIter.remove();
                  this.removedPartitions.add(thisPartition);
                  if (!this.sharedAvailableTablesList.remove(thisPartition) && LOG.isDebugEnabled()) {
                     LOG.debug("Failed to remove partition {} from sharedAvailableTablesList; it may be owned by another thread", thisPartition.getDescription());
                  }
               }
            } else {
               ++numActivePartitions;
            }
         }

         return tableExhausted;
      }
   }

   public TableRuntimeContext nextTable(int threadNumber) throws InterruptedException {
      synchronized(this.partitionStateLock) {
         this.acquireTableAsNeeded(threadNumber);
         TableRuntimeContext partition = (TableRuntimeContext)this.getOwnedTablesQueue().pollFirst();
         if (partition == null) {
            this.lastOwnedPartition.remove();
         } else {
            this.lastOwnedPartition.set(partition);
            this.offerToOwnedTablesQueue(partition, threadNumber);
         }

         return partition;
      }
   }

   @VisibleForTesting
   TableRuntimeContext createNextPartition(TableRuntimeContext lastContext) {
      TableRuntimeContext runtimeContext = TableRuntimeContext.createNextPartition(lastContext);
      TableContext tableContext = lastContext.getSourceTableContext();
      if (runtimeContext != null) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("Creating next partition (number {}) for thread '{}' to work on table '{}'", new Object[]{runtimeContext.getPartitionSequence(), this.getCurrentThreadName(), tableContext.getQualifiedName()});
         }

         if (LOG.isTraceEnabled()) {
            LOG.trace("Offsets for table '{}' partition {}: start=({}), max=({})", new Object[]{tableContext.getQualifiedName(), runtimeContext.getPartitionSequence(), runtimeContext.getPartitionOffsetStart(), runtimeContext.getPartitionOffsetEnd()});
         }
      } else if (LOG.isDebugEnabled()) {
         LOG.debug("Could not create next partition (after number {}) for thread '{}' to work on for table '{}' because offsets ({}) have not yet been captured for every offset column ({})", new Object[]{lastContext.getPartitionSequence(), this.getCurrentThreadName(), tableContext.getQualifiedName(), lastContext.getPartitionOffsetStart(), tableContext.getOffsetColumns()});
      }

      return runtimeContext;
   }

   @VisibleForTesting
   void releaseOwnedTable(TableRuntimeContext tableRuntimeContext, int threadNumber) {
      TableContext sourceContext = tableRuntimeContext.getSourceTableContext();
      String tableName = sourceContext.getQualifiedName();
      LOG.trace("Thread '{}' has released ownership for partition '{}'", this.getCurrentThreadName(), tableRuntimeContext);
      TableRuntimeContext removedPartition = (TableRuntimeContext)this.getOwnedTablesQueue().pollLast();
      Utils.checkState(tableRuntimeContext.equals(removedPartition), Utils.format("Expected table to be remove '{}', Found '{}' at the last of the queue", new Object[]{tableName, removedPartition.getDescription()}));
      synchronized(this.partitionStateLock) {
         boolean containsActiveEntry = this.activeRuntimeContexts.containsEntry(sourceContext, removedPartition);
         if (!containsActiveEntry && !this.sharedAvailableTablesList.isEmpty()) {
            if (LOG.isDebugEnabled()) {
               LOG.debug("Not adding partition '{}' back to the shared queue because it was already removed as an active context, and the queue is not empty", removedPartition.getDescription());
            }
         } else {
            if (tableRuntimeContext.isUsingNonIncrementalLoad()) {
               if (LOG.isDebugEnabled()) {
                  LOG.debug("Not re-adding table {} because it is non-incremental", removedPartition.getDescription());
               }

               return;
            }

            this.sharedAvailableTablesList.add(removedPartition);
            if (!containsActiveEntry) {
               this.activeRuntimeContexts.put(sourceContext, removedPartition);
            }
         }

      }
   }

   void reportDataOrNoMoreData(TableRuntimeContext tableRuntimeContext, int recordCount, int batchSize, boolean resultSetEndReached) {
      this.reportDataOrNoMoreData(tableRuntimeContext, recordCount, batchSize, resultSetEndReached, null, null, null);
   }

   public void reportDataOrNoMoreData(TableRuntimeContext tableRuntimeContext, int recordCount, int batchSize, boolean resultSetEndReached, AtomicBoolean tableFinished, AtomicBoolean schemaFinished, List schemaFinishedTables) {
      TableContext sourceContext = tableRuntimeContext.getSourceTableContext();
      if (recordCount > 0) {
         this.isNoMoreDataEventGeneratedAlready = false;
         this.tablesWithNoMoreData.remove(tableRuntimeContext.getSourceTableContext());
         this.remainingSchemasToTableContexts.put(sourceContext.getSchema(), sourceContext);
         this.completedSchemasToTableContexts.remove(sourceContext.getSchema(), sourceContext);
      }

      boolean noMoreData = recordCount == 0 || resultSetEndReached;
      if (noMoreData) {
         tableRuntimeContext.setMarkedNoMoreData(true);
      }

      if (recordCount > 0) {
         this.maxPartitionWithDataPerTable.put(sourceContext, tableRuntimeContext.getPartitionSequence());
      }

      boolean tableExhausted = this.removePartitionIfNeeded(tableRuntimeContext);
      if (noMoreData && tableExhausted) {
         synchronized(this) {
            if (LOG.isDebugEnabled()) {
               LOG.debug("Table {} exhausted", sourceContext.getQualifiedName());
            }

            boolean newlyFinished = this.tablesWithNoMoreData.add(sourceContext);
            if (newlyFinished && tableFinished != null) {
               tableFinished.set(true);
            }

            boolean remainingSchemaChanged = this.remainingSchemasToTableContexts.remove(sourceContext.getSchema(), sourceContext);
            this.completedSchemasToTableContexts.put(sourceContext.getSchema(), sourceContext);
            if (remainingSchemaChanged && this.remainingSchemasToTableContexts.get(sourceContext.getSchema()).isEmpty() && schemaFinished != null) {
               schemaFinished.set(true);
               if (schemaFinishedTables != null) {
                  this.completedSchemasToTableContexts.get(sourceContext.getSchema()).forEach((t) -> {
                     schemaFinishedTables.add(t.getTableName());
                  });
               }
            }
         }
      }

      if (LOG.isTraceEnabled()) {
         LOG.trace("Just released table {}; Number of Tables With No More Data {}", tableRuntimeContext.getDescription(), this.tablesWithNoMoreData.size());
      }

   }

   public synchronized boolean shouldGenerateNoMoreDataEvent() {
      boolean noMoreData = !this.isNoMoreDataEventGeneratedAlready && this.tablesWithNoMoreData.size() == this.tableContextMap.size();
      if (noMoreData) {
         this.isNoMoreDataEventGeneratedAlready = true;
      }

      return noMoreData;
   }

   public List getAndClearRemovedPartitions() {
      synchronized(this.partitionStateLock) {
         LinkedList returnPartitions = new LinkedList(this.removedPartitions);
         this.removedPartitions.clear();
         return returnPartitions;
      }
   }

   @VisibleForTesting
   public Map getTableContextMap() {
      return this.tableContextMap;
   }

   @VisibleForTesting
   LinkedList getSharedAvailableTablesList() {
      return this.sharedAvailableTablesList;
   }

   @VisibleForTesting
   Set getTablesWithNoMoreData() {
      return this.tablesWithNoMoreData;
   }

   @VisibleForTesting
   Map getThreadNumToMaxTableSlots() {
      return this.threadNumToMaxTableSlots;
   }

   @VisibleForTesting
   int getNumThreads() {
      return this.numThreads;
   }

   @VisibleForTesting
   public ConcurrentMap getMaxPartitionWithDataPerTable() {
      return this.maxPartitionWithDataPerTable;
   }

   @VisibleForTesting
   public SortedSetMultimap getActiveRuntimeContexts() {
      return this.activeRuntimeContexts;
   }

   @VisibleForTesting
   String getAllState() {
      StringBuilder sb = new StringBuilder();
      sb.append("owned: ");
      sb.append(this.getOwnedQueueState());
      sb.append("\nshared: ");
      sb.append(this.getSharedQueueState());
      sb.append("\nactive: ");
      sb.append(this.getActiveContextsState());
      return sb.toString();
   }

   @VisibleForTesting
   String getOwnedQueueState() {
      StringBuilder sb = new StringBuilder();

      TableRuntimeContext item;
      for(Iterator var2 = this.getOwnedTablesQueue().iterator(); var2.hasNext(); sb.append(item.getShortDescription())) {
         item = (TableRuntimeContext)var2.next();
         if (sb.length() > 0) {
            sb.append(",");
         }
      }

      return sb.toString();
   }

   @VisibleForTesting
   String getSharedQueueState() {
      StringBuilder sb = new StringBuilder();

      TableRuntimeContext item;
      for(Iterator var2 = this.sharedAvailableTablesList.iterator(); var2.hasNext(); sb.append(item.getShortDescription())) {
         item = (TableRuntimeContext)var2.next();
         if (sb.length() > 0) {
            sb.append(",");
         }
      }

      return sb.toString();
   }

   @VisibleForTesting
   String getActiveContextsState() {
      StringBuilder sb = new StringBuilder();
      Iterator var2 = this.activeRuntimeContexts.keySet().iterator();

      while(var2.hasNext()) {
         TableContext table = (TableContext)var2.next();
         if (sb.length() > 0) {
            sb.append("\n");
         }

         sb.append(table.getQualifiedName());
         sb.append(": [");
         boolean seen = false;

         for(Iterator var5 = this.activeRuntimeContexts.get(table).iterator(); var5.hasNext(); seen = true) {
            TableRuntimeContext partition = (TableRuntimeContext)var5.next();
            if (seen) {
               sb.append(",");
            }

            sb.append(partition.getPartitionSequence());
            if (partition.isMarkedNoMoreData()) {
               sb.append("*");
            }
         }

         sb.append(": ]");
      }

      return sb.toString();
   }
}
