package com.streamsets.pipeline.stage.conf.datalake;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AzureStorageTypeChooserValues extends BaseEnumChooserValues {
   public AzureStorageTypeChooserValues() {
      super(new AzureStorageType[]{AzureStorageType.ADLSG2, AzureStorageType.BLOB});
   }
}
