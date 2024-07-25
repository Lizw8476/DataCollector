package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class FlattenTypeChooserValues extends BaseEnumChooserValues {
   public FlattenTypeChooserValues() {
      super(FlattenType.class);
   }
}
