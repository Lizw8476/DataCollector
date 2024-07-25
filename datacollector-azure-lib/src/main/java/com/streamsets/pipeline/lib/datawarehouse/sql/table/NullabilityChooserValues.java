package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class NullabilityChooserValues extends BaseEnumChooserValues {
   public NullabilityChooserValues() {
      super(Nullability.class);
   }
}
