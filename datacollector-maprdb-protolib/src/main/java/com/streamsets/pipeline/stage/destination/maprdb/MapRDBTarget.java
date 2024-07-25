package com.streamsets.pipeline.stage.destination.maprdb;

import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.hbase.api.common.producer.StorageType;
import com.streamsets.pipeline.stage.destination.hbase.HBaseTarget;
import java.util.List;

public class MapRDBTarget extends HBaseTarget {
   public MapRDBTarget(HBaseConnectionConfig conf, String hbaseRowKey, StorageType rowKeyStorageType, List hbaseFieldColumnMapping, boolean implicitFieldMapping, boolean ignoreMissingFieldPath, boolean ignoreInvalidColumn, boolean validateTableExistence, String timeDriver) {
      super(conf, hbaseRowKey, rowKeyStorageType, hbaseFieldColumnMapping, implicitFieldMapping, ignoreMissingFieldPath, ignoreInvalidColumn, validateTableExistence, timeDriver);
   }

   protected boolean isReallyHBase() {
      return false;
   }
}
