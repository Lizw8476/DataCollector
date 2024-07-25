package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class WriteOperationChooserValues extends BaseEnumChooserValues {
   public WriteOperationChooserValues() {
      super(WriteOperationType.class);
   }
}
