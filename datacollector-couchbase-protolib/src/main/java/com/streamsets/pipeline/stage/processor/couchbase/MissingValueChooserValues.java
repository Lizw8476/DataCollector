package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class MissingValueChooserValues extends BaseEnumChooserValues {
   public MissingValueChooserValues() {
      super(MissingValueType.class);
   }
}
