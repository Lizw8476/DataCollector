package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class LookupChooserValues extends BaseEnumChooserValues {
   public LookupChooserValues() {
      super(LookupType.class);
   }
}
