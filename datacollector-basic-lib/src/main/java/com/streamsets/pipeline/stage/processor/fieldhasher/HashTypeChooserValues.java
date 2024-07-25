package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class HashTypeChooserValues extends BaseEnumChooserValues {
   public HashTypeChooserValues() {
      super(HashType.class);
   }
}
