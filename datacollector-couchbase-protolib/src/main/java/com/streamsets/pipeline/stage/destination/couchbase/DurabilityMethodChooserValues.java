package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DurabilityMethodChooserValues extends BaseEnumChooserValues {
   public DurabilityMethodChooserValues() {
      super(DurabilityMethodType.class);
   }
}
