package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class EncryptionModeChooserValues extends BaseEnumChooserValues {
   public EncryptionModeChooserValues() {
      super(EncryptionMode.class);
   }
}
