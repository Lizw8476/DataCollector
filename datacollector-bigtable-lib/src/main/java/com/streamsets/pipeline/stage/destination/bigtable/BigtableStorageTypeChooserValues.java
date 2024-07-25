package com.streamsets.pipeline.stage.destination.bigtable;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class BigtableStorageTypeChooserValues extends BaseEnumChooserValues {
   public BigtableStorageTypeChooserValues() {
      super(BigtableStorageType.class);
   }
}
