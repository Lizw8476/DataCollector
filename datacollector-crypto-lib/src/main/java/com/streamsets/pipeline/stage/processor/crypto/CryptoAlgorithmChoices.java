package com.streamsets.pipeline.stage.processor.crypto;

import com.amazonaws.encryptionsdk.CryptoAlgorithm;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CryptoAlgorithmChoices extends BaseEnumChooserValues {
   public CryptoAlgorithmChoices() {
      super(CryptoAlgorithm.class);
   }
}
