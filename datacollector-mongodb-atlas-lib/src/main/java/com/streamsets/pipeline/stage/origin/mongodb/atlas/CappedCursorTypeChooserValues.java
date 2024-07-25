package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CappedCursorTypeChooserValues extends BaseEnumChooserValues {
   public CappedCursorTypeChooserValues() {
      super(CappedCursorType.class);
   }
}
