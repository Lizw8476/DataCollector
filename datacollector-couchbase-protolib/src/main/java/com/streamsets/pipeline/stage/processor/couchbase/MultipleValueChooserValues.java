package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class MultipleValueChooserValues extends BaseEnumChooserValues {
   public MultipleValueChooserValues() {
      super(MultipleValueType.class);
   }
}
