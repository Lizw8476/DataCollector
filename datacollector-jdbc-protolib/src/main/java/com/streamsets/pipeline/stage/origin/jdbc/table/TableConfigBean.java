package com.streamsets.pipeline.stage.origin.jdbc.table;

import java.util.List;
import java.util.Map;

public interface TableConfigBean {
   String DEFAULT_PARTITION_SIZE = "1000000";
   int DEFAULT_MAX_NUM_ACTIVE_PARTITIONS = -1;
   String PARTITIONING_MODE_FIELD = "partitioningMode";
   String MAX_NUM_ACTIVE_PARTITIONS_FIELD = "maxNumActivePartitions";
   String PARTITION_SIZE_FIELD = "partitionSize";
   String PARTITIONING_MODE_DEFAULT_VALUE_STR = "DISABLED";
   PartitioningMode PARTITIONING_MODE_DEFAULT_VALUE = PartitioningMode.valueOf("DISABLED");
   String ENABLE_NON_INCREMENTAL_FIELD = "enableNonIncremental";
   boolean IS_TABLE_PATTERN_LIST_PROVIDED_DEFAULT_VALUE = false;
   boolean ENABLE_NON_INCREMENTAL_DEFAULT_VALUE = true;
   String ALLOW_LATE_TABLE = "commonSourceConfigBean.allowLateTable";
   String QUERY_INTERVAL_FIELD = "commonSourceConfigBean.queryInterval";
   String QUERIES_PER_SECOND_FIELD = "commonSourceConfigBean.queriesPerSecond";
   String DBO = "dbo";

   String getSchema();

   boolean isTablePatternListProvided();

   String getTablePattern();

   List getTablePatternList();

   String getTableExclusionPattern();

   String getSchemaExclusionPattern();

   boolean isOverrideDefaultOffsetColumns();

   List getOffsetColumns();

   Map getOffsetColumnToInitialOffsetValue();

   Map getOffsetColumnToLastOffsetValue();

   boolean isEnableNonIncremental();

   PartitioningMode getPartitioningMode();

   String getPartitionSize();

   int getMaxNumActivePartitions();

   String getExtraOffsetColumnConditions();
}
