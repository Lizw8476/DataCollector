package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyMetaData;
import com.streamsets.pipeline.stage.origin.jdbc.table.PartitioningMode;
import com.streamsets.pipeline.stage.origin.jdbc.table.QuoteChar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TableContext {
   protected static final Logger LOG = LoggerFactory.getLogger(TableContext.class);
   private final DatabaseVendor vendor;
   private String vendorName;
   private final QuoteChar quoteChar;
   private final String schema;
   private final String tableName;
   private final LinkedHashMap<String, Integer> offsetColumnToType;
   private final Map<String, String> offsetColumnToPartitionOffsetAdjustments;
   private final Map<String, String> offsetColumnToMinValues;
   private final Map<String, String> offsetColumnToMaxValues;
   private final boolean enableNonIncremental;
   private final PartitioningMode partitioningMode;
   private final int maxNumActivePartitions;
   private final String extraOffsetColumnConditions;
   private final boolean partitionable;
   private Map<String, String> offsetColumnToStartOffset;
   private Map<String, String> offsetColumnToEndOffset;
   private Map<String, Integer> columnToType;
   private long offset;
   private List primaryKeys;
   private PrimaryKeyMetaData primaryKeysMetaData;

   public TableContext(DatabaseVendor vendor, QuoteChar quoteChar, String schema, String tableName, LinkedHashMap offsetColumnToType, Map offsetColumnToStartOffset, Map offsetColumnToPartitionOffsetAdjustments, Map offsetColumnToMinValues, Map offsetColumnToMaxValues, boolean enableNonIncremental, PartitioningMode partitioningMode, int maxNumActivePartitions, String extraOffsetColumnConditions, long offset) {
      this(vendor, quoteChar, schema, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetColumnToPartitionOffsetAdjustments, offsetColumnToMinValues, offsetColumnToMaxValues, enableNonIncremental, partitioningMode, maxNumActivePartitions, extraOffsetColumnConditions);
      this.offset = offset;
   }

   public TableContext(DatabaseVendor vendor, QuoteChar quoteChar, String schema, String tableName, LinkedHashMap offsetColumnToType, Map offsetColumnToStartOffset, Map offsetColumnToPartitionOffsetAdjustments, Map offsetColumnToMinValues, Map offsetColumnToMaxValues, boolean enableNonIncremental, PartitioningMode partitioningMode, int maxNumActivePartitions, String extraOffsetColumnConditions, long offset, List primaryKeys, PrimaryKeyMetaData primaryKeyMetaData) {
      this(vendor, quoteChar, schema, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetColumnToPartitionOffsetAdjustments, offsetColumnToMinValues, offsetColumnToMaxValues, enableNonIncremental, partitioningMode, maxNumActivePartitions, extraOffsetColumnConditions);
      this.offset = offset;
      this.primaryKeys = primaryKeys;
      this.primaryKeysMetaData = primaryKeyMetaData;
   }

   public TableContext(DatabaseVendor vendor, QuoteChar quoteChar, String schema, String tableName, LinkedHashMap offsetColumnToType, Map offsetColumnToStartOffset, Map offsetColumnToPartitionOffsetAdjustments, Map offsetColumnToMinValues, Map offsetColumnToMaxValues, boolean enableNonIncremental, PartitioningMode partitioningMode, int maxNumActivePartitions, String extraOffsetColumnConditions) {
      this.offsetColumnToType = new LinkedHashMap();
      this.offsetColumnToPartitionOffsetAdjustments = new HashMap();
      this.offsetColumnToMinValues = new HashMap();
      this.offsetColumnToMaxValues = new HashMap();
      this.offsetColumnToStartOffset = new HashMap();
      this.offsetColumnToEndOffset = new HashMap();
      this.columnToType = new LinkedHashMap();
      this.vendor = vendor;
      this.quoteChar = quoteChar;
      this.schema = schema;
      this.tableName = tableName;
      if (offsetColumnToType != null) {
         this.offsetColumnToType.putAll(offsetColumnToType);
      }

      if (offsetColumnToStartOffset != null) {
         this.offsetColumnToStartOffset.putAll(offsetColumnToStartOffset);
      }

      if (offsetColumnToMinValues != null) {
         this.offsetColumnToMinValues.putAll(offsetColumnToMinValues);
      }

      if (offsetColumnToMaxValues != null) {
         this.offsetColumnToMaxValues.putAll(offsetColumnToMaxValues);
      }

      this.extraOffsetColumnConditions = extraOffsetColumnConditions;
      this.enableNonIncremental = enableNonIncremental;
      this.partitioningMode = partitioningMode;
      this.maxNumActivePartitions = maxNumActivePartitions;
      if (offsetColumnToPartitionOffsetAdjustments != null) {
         this.offsetColumnToPartitionOffsetAdjustments.putAll(offsetColumnToPartitionOffsetAdjustments);
      }

      this.partitionable = isPartitionable(this);
   }

   public TableContext(DatabaseVendor vendor, String vendorName, QuoteChar quoteChar, String schema, String tableName, LinkedHashMap offsetColumnToType, Map offsetColumnToStartOffset, Map offsetColumnToPartitionOffsetAdjustments, Map offsetColumnToMinValues, Map offsetColumnToMaxValues, boolean enableNonIncremental, PartitioningMode partitioningMode, int maxNumActivePartitions, String extraOffsetColumnConditions, List primaryKeys, PrimaryKeyMetaData primaryKeyMetaData) {
      this(vendor, quoteChar, schema, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetColumnToPartitionOffsetAdjustments, offsetColumnToMinValues, offsetColumnToMaxValues, enableNonIncremental, partitioningMode, maxNumActivePartitions, extraOffsetColumnConditions);
      this.primaryKeys = primaryKeys;
      this.primaryKeysMetaData = primaryKeyMetaData;
      this.vendorName = vendorName;
   }

   public TableContext(DatabaseVendor vendor, String vendorName, QuoteChar quoteChar, String schema, String tableName, LinkedHashMap offsetColumnToType, Map offsetColumnToStartOffset, Map offsetColumnToPartitionOffsetAdjustments, Map offsetColumnToMinValues, Map offsetColumnToMaxValues, boolean enableNonIncremental, PartitioningMode partitioningMode, int maxNumActivePartitions, String extraOffsetColumnConditions, List primaryKeys, PrimaryKeyMetaData primaryKeyMetaData, Map columnNameToType, Map offsetColumnToEndOffset) {
      this(vendor, vendorName, quoteChar, schema, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetColumnToPartitionOffsetAdjustments, offsetColumnToMinValues, offsetColumnToMaxValues, enableNonIncremental, partitioningMode, maxNumActivePartitions, extraOffsetColumnConditions, primaryKeys, primaryKeyMetaData);
      this.columnToType = columnNameToType;
      this.offsetColumnToEndOffset = offsetColumnToEndOffset;
   }

   public String getVendorName() {
      return this.vendorName;
   }

   public String getSchema() {
      return this.schema;
   }

   public String getTableName() {
      return this.tableName;
   }

   public String getQualifiedName() {
      return TableContextUtil.getQualifiedTableName(this.schema, this.tableName);
   }

   public Map getOffsetColumnToType() {
      return Collections.unmodifiableMap(this.offsetColumnToType);
   }

   public Set getOffsetColumns() {
      return this.offsetColumnToType.keySet();
   }

   public int getOffsetColumnType(String partitionColumn) {
      return (Integer)this.offsetColumnToType.get(partitionColumn);
   }

   public boolean isOffsetOverriden() {
      return !this.offsetColumnToStartOffset.isEmpty();
   }

   public Map<String, String> getOffsetColumnToStartOffset() {
      return this.offsetColumnToStartOffset;
   }

   public Map<String, String> getOffsetColumnToEndOffset() {
      return this.offsetColumnToEndOffset;
   }

   public Map getOffsetColumnToPartitionOffsetAdjustments() {
      return this.offsetColumnToPartitionOffsetAdjustments;
   }

   public Map getOffsetColumnToMinValues() {
      return Collections.unmodifiableMap(this.offsetColumnToMinValues);
   }

   public void updateOffsetColumnToMaxValues(Map updatedMaxValues) {
      synchronized(this.offsetColumnToMaxValues) {
         this.offsetColumnToMaxValues.clear();
         this.offsetColumnToMaxValues.putAll(updatedMaxValues);
      }
   }

   public Map getOffsetColumnToMaxValues() {
      synchronized(this.offsetColumnToMaxValues) {
         return Collections.unmodifiableMap(this.offsetColumnToMaxValues);
      }
   }

   public boolean isNonIncrementalLoadRequired() {
      return this.isEnableNonIncremental() && this.getOffsetColumns().isEmpty();
   }

   public boolean isEnableNonIncremental() {
      return this.enableNonIncremental;
   }

   public boolean isPartitionable() {
      return this.partitionable;
   }

   public PartitioningMode getPartitioningMode() {
      return this.partitioningMode;
   }

   public int getMaxNumActivePartitions() {
      return this.maxNumActivePartitions;
   }

   public void clearStartOffset() {
      this.offsetColumnToStartOffset.clear();
   }

   public String getExtraOffsetColumnConditions() {
      return this.extraOffsetColumnConditions;
   }

   public DatabaseVendor getVendor() {
      return this.vendor;
   }

   public QuoteChar getQuoteChar() {
      return this.quoteChar;
   }

   public long getOffset() {
      return this.offset;
   }

   public void setPrimaryKeysInformation(List primaryKeys, PrimaryKeyMetaData primaryKeyMetaData) {
      this.primaryKeys = primaryKeys;
      this.primaryKeysMetaData = primaryKeyMetaData;
   }

   public PrimaryKeyMetaData getPrimaryKeysMetaData() {
      return this.primaryKeysMetaData;
   }

   public List getPrimaryKeys() {
      return this.primaryKeys;
   }

   public static boolean isPartitionableType(DatabaseVendor vendor, int sqlType) {
      Set vendorTypes = (Set)TableContextUtil.VENDOR_PARTITIONABLE_TYPES.getOrDefault(vendor, Collections.emptySet());
      return vendorTypes.contains(sqlType) ? true : TableContextUtil.PARTITIONABLE_TYPES.contains(sqlType);
   }

   private static boolean isPartitionable(TableContext sourceTableContext) {
      return isPartitionable(sourceTableContext, null);
   }

   public static boolean isPartitionable(TableContext sourceTableContext, List outputReasons) {
      String tableName = sourceTableContext.getQualifiedName();
      List reasons = new LinkedList();
      if (sourceTableContext.isNonIncrementalLoadRequired()) {
         reasons.add(String.format("Table %s is not partitionable because it requires using non-incremental loading", tableName));
      }

      if (sourceTableContext.getOffsetColumns().size() > 1) {
         reasons.add(String.format("Table %s is not partitionable because it has more than one offset column: %s", tableName, String.join(", ", sourceTableContext.getOffsetColumns())));
      }

      Iterator var4 = sourceTableContext.getOffsetColumnToType().entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry offsetColToType = (Map.Entry)var4.next();

         int type;
         try {
            type = (Integer)offsetColToType.getValue();
         } catch (NullPointerException var8) {
            throw new RuntimeException("Error Retrieving Data due to inconsistent data in Database");
         }

         if (!isPartitionableType(sourceTableContext.getVendor(), type)) {
            reasons.add(String.format("Table %s is not partitionable because %s column (type %s) is not partitionable", tableName, offsetColToType.getKey(), TableContextUtil.nameForType(sourceTableContext.getVendor(), type)));
         }

         if (!sourceTableContext.getOffsetColumnToMinValues().containsKey(offsetColToType.getKey())) {
            reasons.add(String.format("Table %s is not partitionable because %s column (type %s) did not have a minimum value available at pipeline start time; only tables with with at least one row can be partitioned", tableName, offsetColToType.getKey(), TableContextUtil.nameForType(sourceTableContext.getVendor(), type)));
         }
      }

      if (reasons.isEmpty()) {
         return true;
      } else {
         if (outputReasons != null) {
            outputReasons.addAll(reasons);
         }

         if (LOG.isDebugEnabled()) {
            var4 = reasons.iterator();

            while(var4.hasNext()) {
               String reason = (String)var4.next();
               LOG.debug(reason);
            }
         }

         return false;
      }
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         TableContext that = (TableContext)o;
         return Objects.equals(this.schema, that.schema) && Objects.equals(this.tableName, that.tableName);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.schema, this.tableName});
   }

   public String toString() {
      return String.format("TableContext{schema='%s', tableName='%s'}", this.schema, this.tableName);
   }

   public void setColumnToType(Map columnToType) {
      this.columnToType = columnToType;
   }

   public Map getColumnToType() {
      return this.columnToType;
   }
}
