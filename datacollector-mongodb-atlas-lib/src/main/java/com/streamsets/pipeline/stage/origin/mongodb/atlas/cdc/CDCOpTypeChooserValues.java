package com.streamsets.pipeline.stage.origin.mongodb.atlas.cdc;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CDCOpTypeChooserValues extends BaseEnumChooserValues {
   public CDCOpTypeChooserValues() {
      super(CDCOpType.class);
   }
}
