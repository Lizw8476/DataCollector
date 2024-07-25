package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PartitionTypeChooserValues extends BaseEnumChooserValues {
   public PartitionTypeChooserValues() {
      super(PartitionType.class);
   }
}
