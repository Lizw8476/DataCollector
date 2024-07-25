package com.streamsets.pipeline.hbase.api.common.producer;

public class ColumnInfo {
   public final HBaseColumn hbaseColumn;
   public final StorageType storageType;

   public ColumnInfo(HBaseColumn hbaseColumn, StorageType hbaseStorageType) {
      this.hbaseColumn = hbaseColumn;
      this.storageType = hbaseStorageType;
   }
}
