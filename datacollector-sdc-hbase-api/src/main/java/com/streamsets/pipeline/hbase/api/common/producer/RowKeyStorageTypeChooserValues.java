package com.streamsets.pipeline.hbase.api.common.producer;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class RowKeyStorageTypeChooserValues extends BaseEnumChooserValues {
   public RowKeyStorageTypeChooserValues() {
      super(new StorageType[]{StorageType.BINARY, StorageType.TEXT});
   }
}
