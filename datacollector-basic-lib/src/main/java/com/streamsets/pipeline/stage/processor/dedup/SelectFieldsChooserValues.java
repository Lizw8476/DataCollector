package com.streamsets.pipeline.stage.processor.dedup;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SelectFieldsChooserValues extends BaseEnumChooserValues {
   public SelectFieldsChooserValues() {
      super(SelectFields.class);
   }
}
