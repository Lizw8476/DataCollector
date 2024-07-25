package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class UnsupportedOperationChooserValues extends BaseEnumChooserValues {
   public UnsupportedOperationChooserValues() {
      super(UnsupportedOperationType.class);
   }
}
