package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PartitionBoundaryChooserValues extends BaseEnumChooserValues {
   public PartitionBoundaryChooserValues() {
      super(PartitionBoundary.class);
   }
}
