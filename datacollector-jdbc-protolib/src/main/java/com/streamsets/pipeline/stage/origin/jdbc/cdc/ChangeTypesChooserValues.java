package com.streamsets.pipeline.stage.origin.jdbc.cdc;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ChangeTypesChooserValues extends BaseEnumChooserValues {
   public ChangeTypesChooserValues() {
      super(ChangeTypeValues.class);
   }
}
