package com.streamsets.pipeline.stage.origin.mongodb.oplog;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class OplogOpTypeChooserValues extends BaseEnumChooserValues {
   public OplogOpTypeChooserValues() {
      super(OplogOpType.class);
   }
}
