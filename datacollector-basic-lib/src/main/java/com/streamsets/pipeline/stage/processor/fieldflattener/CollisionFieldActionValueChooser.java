package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CollisionFieldActionValueChooser extends BaseEnumChooserValues {
   public CollisionFieldActionValueChooser() {
      super(CollisionFieldAction.class);
   }
}
