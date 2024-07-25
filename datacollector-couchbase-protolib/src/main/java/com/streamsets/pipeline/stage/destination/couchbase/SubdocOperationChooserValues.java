package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SubdocOperationChooserValues extends BaseEnumChooserValues {
   public SubdocOperationChooserValues() {
      super(SubdocOperationType.class);
   }
}
