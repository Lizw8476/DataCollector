package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DurabilityLevelChooserValues extends BaseEnumChooserValues {
   public DurabilityLevelChooserValues() {
      super(DurabilityLevel.class);
   }
}
