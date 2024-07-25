package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveType;

public class PartitionColumnTypeChooserValues extends BaseEnumChooserValues {
   public PartitionColumnTypeChooserValues() {
      super(new HiveType[]{HiveType.INT, HiveType.BIGINT, HiveType.STRING});
   }
}
