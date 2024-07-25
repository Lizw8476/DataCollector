package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DictionaryChooserValues extends BaseEnumChooserValues {
   public DictionaryChooserValues() {
      super(DictionaryValues.class);
   }
}
