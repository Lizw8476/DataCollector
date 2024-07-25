package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PartitioningModeChooserValues extends BaseEnumChooserValues {
   public PartitioningModeChooserValues() {
      super(PartitioningMode.class);
   }
}
