package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.collect.MultimapBuilder;
import com.google.common.collect.Sets;
import com.google.common.collect.SortedSetMultimap;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.table.PartitioningMode;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TableRuntimeContext {
   public static final int NON_PARTITIONED_SEQUENCE = -1;
   private static final Logger LOG = LoggerFactory.getLogger(TableRuntimeContext.class);
   public static final String TABLE_NAME_KEY = "tableName";
   public static final String PARTITIONED_KEY = "partitioned";
   public static final String PARTITION_SEQUENCE_KEY = "partitionSequence";
   public static final String PARTITION_START_OFFSETS_KEY = "partitionStartOffsets";
   public static final String PARTITION_MAX_OFFSETS_KEY = "partitionMaxOffsets";
   public static final String USING_NON_INCREMENTAL_LOAD_KEY = "usingNonIncrementalLoad";
   public static final String NON_INCREMENTAL_LOAD_OFFSET_COMPLETED_KEY = "completed";
   private final TableContext sourceTableContext;
   private final boolean partitioned;
   private final boolean usingNonIncrementalLoad;
   private final int partitionSequence;
   private final Map<String, String> partitionOffsetStart;
   private final Map<String, String> partitionOffsetEnd;
   private final Map<String, String> initialStoredOffsets;
   private boolean anyOffsetsRecorded;
   private boolean markedNoMoreData;
   private boolean resultSetProduced;
   private Map<String, String> firstRecordedOffsets;
   private boolean firstRecordedOffsetsPassed;
   public static final String OFFSET_KEY_VALUE_SEPARATOR = "=";
   public static final String OFFSET_TERM_SEPARATOR = ";;;";

   public static TableRuntimeContext createInitialPartition(TableContext sourceTableContext) {
      return createInitialPartition(sourceTableContext, null);
   }

   public static TableRuntimeContext createInitialPartition(TableContext sourceTableContext, Map storedOffsets) {
      boolean useNonIncrementalLoad = sourceTableContext.isNonIncrementalLoadRequired();
      return sourceTableContext.getPartitioningMode() != PartitioningMode.DISABLED && sourceTableContext.isPartitionable() ? new TableRuntimeContext(sourceTableContext, useNonIncrementalLoad, true, 1, sourceTableContext.getOffsetColumnToStartOffset(), sourceTableContext.getOffsetColumnToEndOffset(), storedOffsets) : new TableRuntimeContext(sourceTableContext, useNonIncrementalLoad, false, -1, sourceTableContext.getOffsetColumnToStartOffset(), sourceTableContext.getOffsetColumnToEndOffset(), storedOffsets);
   }

   public TableRuntimeContext(TableContext sourceTableContext, boolean usingNonIncrementalLoad, boolean partitioned, int partitionSequence, Map partitionOffsetStart, Map partitionOffsetEnd) {
      this(sourceTableContext, usingNonIncrementalLoad, partitioned, partitionSequence, partitionOffsetStart, partitionOffsetEnd, null);
   }

   TableRuntimeContext(TableContext sourceTableContext, boolean usingNonIncrementalLoad, boolean partitioned, int partitionSequence, Map partitionOffsetStart, Map partitionOffsetEnd, Map initialStoredOffsets) {
      this.partitionOffsetStart = new HashMap();
      this.partitionOffsetEnd = new HashMap();
      this.initialStoredOffsets = new HashMap();
      this.anyOffsetsRecorded = false;
      this.markedNoMoreData = false;
      this.resultSetProduced = false;
      this.firstRecordedOffsetsPassed = false;
      Utils.checkNotNull(sourceTableContext, "sourceTableContext");
      this.sourceTableContext = sourceTableContext;
      this.partitioned = partitioned;
      this.usingNonIncrementalLoad = usingNonIncrementalLoad;
      this.partitionSequence = partitionSequence;
      if (partitionOffsetStart != null) {
         this.partitionOffsetStart.putAll(partitionOffsetStart);
      }

      if (partitionOffsetEnd != null) {
         this.partitionOffsetEnd.putAll(partitionOffsetEnd);
         if (!this.sourceTableContext.getOffsetColumnToEndOffset().isEmpty()) {
            this.sourceTableContext.getOffsetColumnToEndOffset().forEach((col, offset) -> {
               if (JdbcUtil.checkIfFirstOffsetExceedsSecond((String)this.partitionOffsetEnd.get(col), offset, (Integer)this.sourceTableContext.getColumnToType().get(col))) {
                  this.partitionOffsetEnd.put(col, offset);
               }

            });
         }
      }

      if (initialStoredOffsets != null) {
         this.initialStoredOffsets.putAll(initialStoredOffsets);
      }

      Map minOffsetValues = sourceTableContext.getOffsetColumnToMinValues();
      Map maxOffsetValues = sourceTableContext.getOffsetColumnToMaxValues();
      if (partitionSequence == 1) {
         if (!minOffsetValues.isEmpty()) {
            if (this.partitionOffsetStart.isEmpty()) {
               this.partitionOffsetStart.putAll(minOffsetValues);
            } else {
               TableContextUtil.updateOffsetMapwithMinMax(sourceTableContext, this.partitionOffsetStart, minOffsetValues, OffsetComparisonType.MAXIMUM);
            }
         }

         if (this.partitionOffsetEnd.isEmpty()) {
            this.partitionOffsetStart.forEach((col, offset) -> {
               this.partitionOffsetEnd.put(col, TableContextUtil.generateNextPartitionOffset(sourceTableContext, col, offset));
            });
         } else {
            this.partitionOffsetStart.forEach((col, offset) -> {
               String endOffset = TableContextUtil.generateNextPartitionOffset(sourceTableContext, col, offset);
               if (JdbcUtil.checkIfFirstOffsetExceedsSecond((String)this.partitionOffsetEnd.get(col), endOffset, (Integer)sourceTableContext.getColumnToType().get(col))) {
                  this.partitionOffsetEnd.put(col, endOffset);
               }

            });
         }
      }

      if (LOG.isDebugEnabled()) {
         LOG.debug("Table {} partition sequence {} created with offsets from {} to {}", new Object[]{sourceTableContext.getQualifiedName(), partitionSequence, this.partitionOffsetStart, this.partitionOffsetEnd});
      }

   }

   public static SortedSetMultimap buildSortedPartitionMap() {
      return MultimapBuilder.hashKeys().treeSetValues(Comparator.comparingInt(TableRuntimeContext::getPartitionSequence)).build();
   }

   public TableContext getSourceTableContext() {
      return this.sourceTableContext;
   }

   public boolean isPartitioned() {
      return this.partitioned;
   }

   public boolean isUsingNonIncrementalLoad() {
      return this.usingNonIncrementalLoad;
   }

   public int getPartitionSequence() {
      return this.partitionSequence;
   }

   public Map<String, String> getPartitionOffsetStart() {
      return this.partitionOffsetStart != null ? Collections.unmodifiableMap(this.partitionOffsetStart) : null;
   }

   public Map getPartitionOffsetEnd() {
      return this.partitionOffsetEnd != null ? Collections.unmodifiableMap(this.partitionOffsetEnd) : null;
   }

   public Map getInitialStoredOffsets() {
      return this.initialStoredOffsets != null ? Collections.unmodifiableMap(this.initialStoredOffsets) : null;
   }

   private static String checkAndReturnOffsetTermValue(String term, String name, int position, String fullOffsetKey) {
      String[] parts = StringUtils.splitByWholeSeparator(term, "=", 2);
      Utils.checkState(parts.length == 2, String.format("Illegal offset term for %s (position %d separated by %s).  Should be in form %s%s<value>.  Full offset: %s", name, position, ";;;", name, "=", fullOffsetKey));
      return parts[1];
   }

   public static SortedSetMultimap initializeAndUpgradeFromV1Offsets(Map tableContextMap, Map offsets, Set offsetKeysToRemove) throws StageException {
      SortedSetMultimap returnMap = buildSortedPartitionMap();
      Iterator var4 = tableContextMap.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry tableEntry = (Map.Entry)var4.next();
         String tableName = (String)tableEntry.getKey();
         TableContext tableContext = (TableContext)tableEntry.getValue();
         String offsetValue = null;
         Map storedOffsets = null;
         if (offsets.containsKey(tableName)) {
            offsetValue = (String)offsets.remove(tableName);
            storedOffsets = OffsetQueryUtil.validateStoredAndSpecifiedOffset(tableContext, offsetValue);
            offsetKeysToRemove.add(tableName);
            Map startingOffsets = OffsetQueryUtil.getOffsetsFromSourceKeyRepresentation(offsetValue);
            tableContext.getOffsetColumnToStartOffset().putAll(startingOffsets);
         }

         TableRuntimeContext partition = createInitialPartition(tableContext, storedOffsets);
         returnMap.put(tableContext, partition);
         if (offsetValue != null) {
            offsets.put(partition.getOffsetKey(), offsetValue);
         }
      }

      return returnMap;
   }

   public static SortedSetMultimap buildPartitionsFromStoredV2Offsets(Map tableContextMap, Map offsets, Set excludeTables, Map newCommitOffsets) throws StageException {
      SortedSetMultimap returnMap = buildSortedPartitionMap();
      Iterator var5 = offsets.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry offsetEntry = (Map.Entry)var5.next();
         String offsetKey = (String)offsetEntry.getKey();
         String offsetValue = (String)offsetEntry.getValue();
         LOG.debug("Parsing offset with key {}", offsetKey);
         String[] parts = StringUtils.splitByWholeSeparator(offsetKey, ";;;");
         if (parts.length < 5 || parts.length > 6) {
            throw new IllegalStateException(String.format("Offset was not in correct format.  Expected 5 or 6 parts separated by %s to represent %s, %s, %s, %s, %s, and - optionally - %s, respectively.  Invalid offset key: %s", ";;;", "tableName", "partitioned", "partitionSequence", "partitionStartOffsets", "partitionMaxOffsets", "usingNonIncrementalLoad", offsetKey));
         }

         String qualifiedTableName = checkAndReturnOffsetTermValue(parts[0], "tableName", 1, offsetKey);
         String partitionedStr = checkAndReturnOffsetTermValue(parts[1], "partitioned", 2, offsetKey);
         boolean partitioned = Boolean.valueOf(partitionedStr);
         String partitionSequenceStr = checkAndReturnOffsetTermValue(parts[2], "partitionSequence", 3, offsetKey);

         int partSeq;
         try {
            partSeq = Integer.parseInt(partitionSequenceStr);
         } catch (NumberFormatException var25) {
            throw new IllegalStateException(String.format("Illegal partitionSequence value (3rd term separated by %s) in stored offset key; should be integer: %s", ";;;", offsetKey), var25);
         }

         String partitionStartOffsetsStr = checkAndReturnOffsetTermValue(parts[3], "partitionStartOffsets", 4, offsetKey);
         Map startOffsets = OffsetQueryUtil.getOffsetsFromSourceKeyRepresentation(partitionStartOffsetsStr);
         String partitionMaxOffsetsStr = checkAndReturnOffsetTermValue(parts[4], "partitionMaxOffsets", 5, offsetKey);
         Map maxOffsets = OffsetQueryUtil.getOffsetsFromSourceKeyRepresentation(partitionMaxOffsetsStr);
         boolean usingNonIncrementalLoad = false;
         if (parts.length == 6) {
            String usingNonIncrementalLoadStr = checkAndReturnOffsetTermValue(parts[5], "usingNonIncrementalLoad", 6, offsetKey);
            usingNonIncrementalLoad = BooleanUtils.toBoolean(usingNonIncrementalLoadStr);
         }

         if (!tableContextMap.containsKey(qualifiedTableName)) {
            LOG.warn(String.format("Ignoring offset for table (partitioned=%b) %s with sequence %d", partitioned, qualifiedTableName, partSeq));
         } else {
            TableContext tableContext = (TableContext)tableContextMap.get(qualifiedTableName);
            TableRuntimeContext partition = null;
            if (usingNonIncrementalLoad) {
               boolean completed = false;
               Map offsetMap = OffsetQueryUtil.getOffsetsFromSourceKeyRepresentation(offsetValue);
               String checkStateMsg = String.format("offset value for table using non-incremental load (key \"%s\") should be a map with at most a single key called %s (which has a boolean value), but was: %s", offsetKey, "completed", offsetValue);
               Utils.checkState(offsetMap.size() <= 1, checkStateMsg);
               if (!offsetMap.isEmpty()) {
                  Utils.checkState(offsetMap.containsKey("completed"), checkStateMsg);
                  completed = Boolean.valueOf((String)offsetMap.get("completed"));
               }

               if (completed) {
                  LOG.info("Table {} was marked completed by a non-incremental load, so it will not be added again unless the origin is reset", qualifiedTableName);
                  excludeTables.add(tableContext);
               } else {
                  partition = new TableRuntimeContext(tableContext, usingNonIncrementalLoad, partitioned, partSeq, startOffsets, maxOffsets, Collections.emptyMap());
               }
            } else {
               Map initialStoredOffsets = OffsetQueryUtil.validateStoredAndSpecifiedOffset(tableContext, offsetValue);
               partition = new TableRuntimeContext(tableContext, usingNonIncrementalLoad, partitioned, partSeq, startOffsets, maxOffsets, initialStoredOffsets);
            }

            if (partition != null) {
               newCommitOffsets.put(partition.getOffsetKey(), offsetValue);
               returnMap.put(tableContext, partition);
            } else {
               newCommitOffsets.put(offsetKey, offsetValue);
            }
         }
      }

      return returnMap;
   }

   private static final void appendOffsetTerm(StringBuilder sb, String name, String value, boolean last) {
      sb.append(name);
      sb.append("=");
      sb.append(value);
      if (!last) {
         sb.append(";;;");
      }

   }

   public String getOffsetKey() {
      StringBuilder sb = new StringBuilder();
      appendOffsetTerm(sb, "tableName", this.sourceTableContext.getQualifiedName(), false);
      appendOffsetTerm(sb, "partitioned", String.valueOf(this.isPartitioned()), false);
      appendOffsetTerm(sb, "partitionSequence", String.valueOf(this.getPartitionSequence()), false);
      appendOffsetTerm(sb, "partitionStartOffsets", OffsetQueryUtil.getSourceKeyOffsetsRepresentation(this.partitionOffsetStart), false);
      appendOffsetTerm(sb, "partitionMaxOffsets", OffsetQueryUtil.getSourceKeyOffsetsRepresentation(this.partitionOffsetEnd), false);
      appendOffsetTerm(sb, "usingNonIncrementalLoad", String.valueOf(this.usingNonIncrementalLoad), true);
      return sb.toString();
   }

   public static TableRuntimeContext createNextPartition(TableRuntimeContext lastPartition) {
      if (!lastPartition.isPartitioned()) {
         throw new IllegalStateException("lastPartition TableRuntimeContext was not partitioned");
      } else {
         Set offsetColumns = lastPartition.getSourceTableContext().getOffsetColumns();
         Map startingPartitionOffsets = lastPartition.getPartitionOffsetStart();
         if (startingPartitionOffsets.size() < offsetColumns.size()) {
            if (LOG.isTraceEnabled()) {
               LOG.trace("Cannot create next partition after {} since we are missing values for offset columns {}", lastPartition.getPartitionSequence(), Sets.difference(offsetColumns, startingPartitionOffsets.keySet()));
            }

            return null;
         } else {
            Map<String, String> nextStartingOffsets = new HashMap();
            Map nextMaxOffsets = new HashMap();
            int newPartitionSequence = lastPartition.partitionSequence > 0 ? lastPartition.partitionSequence + 1 : 1;
            lastPartition.partitionOffsetStart.forEach((col, off) -> {
               String basedOnStartOffset = lastPartition.generateNextPartitionOffset(col, off);
               nextStartingOffsets.put(col, basedOnStartOffset);
            });
            nextStartingOffsets.forEach((col, off) -> {
               nextMaxOffsets.put(col, lastPartition.generateNextPartitionOffset(col, off));
            });
            TableRuntimeContext nextPartition = new TableRuntimeContext(lastPartition.sourceTableContext, lastPartition.usingNonIncrementalLoad, lastPartition.partitioned, newPartitionSequence, nextStartingOffsets, nextMaxOffsets);
            return nextPartition;
         }
      }
   }

   public String generateNextPartitionOffset(String column, String offset) {
      return TableContextUtil.generateNextPartitionOffset(this.sourceTableContext, column, offset);
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         TableRuntimeContext that = (TableRuntimeContext)o;
         return this.partitioned == that.partitioned && this.usingNonIncrementalLoad == that.usingNonIncrementalLoad && this.partitionSequence == that.partitionSequence && Objects.equals(this.sourceTableContext, that.sourceTableContext);
      } else {
         return false;
      }
   }

   public String toString() {
      return String.format("tableName = %s, partitionSequence = %s, partitionOffsetStart = %s, partitionOffsetEnd = %s", this.sourceTableContext.getQualifiedName(), this.partitionSequence, this.partitionOffsetStart, this.partitionOffsetEnd);
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.sourceTableContext, this.partitioned, this.partitionSequence, this.usingNonIncrementalLoad});
   }

   public String getDescription() {
      return this.getOffsetKey();
   }

   public String getShortDescription() {
      return this.getQualifiedName() + ";" + this.getPartitionSequence();
   }

   public String getQualifiedName() {
      return this.sourceTableContext.getQualifiedName();
   }

   public void recordColumnOffset(String column, String offset) {
      this.recordColumnOffsets(Collections.singletonMap(column, offset));
   }

   public void recordColumnOffsets(Map nextOffsets) {
      this.anyOffsetsRecorded = true;
      if (this.firstRecordedOffsets == null) {
         this.firstRecordedOffsets = new HashMap(nextOffsets);
      } else if (!this.firstRecordedOffsets.equals(nextOffsets)) {
         this.firstRecordedOffsetsPassed = true;
      }

   }

   public boolean isAnyOffsetsRecorded() {
      return this.anyOffsetsRecorded;
   }

   public boolean isMarkedNoMoreData() {
      return this.markedNoMoreData;
   }

   public void setMarkedNoMoreData(boolean markedNoMoreData) {
      this.markedNoMoreData = markedNoMoreData;
   }

   public boolean isResultSetProduced() {
      return this.resultSetProduced;
   }

   public void setResultSetProduced(boolean resultSetProduced) {
      this.resultSetProduced = resultSetProduced;
   }

   public boolean isFirstRecordedOffsetsPassed() {
      return this.firstRecordedOffsetsPassed;
   }
}
