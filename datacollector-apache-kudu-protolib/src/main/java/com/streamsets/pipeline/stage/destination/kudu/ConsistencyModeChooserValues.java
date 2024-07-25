package com.streamsets.pipeline.stage.destination.kudu;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ConsistencyModeChooserValues extends BaseEnumChooserValues {
   public ConsistencyModeChooserValues() {
      super(ConsistencyMode.class);
   }
}
