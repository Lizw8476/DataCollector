package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class MasterKeyProviderChoices extends BaseEnumChooserValues {
   public MasterKeyProviderChoices() {
      super(MasterKeyProviders.class);
   }
}
