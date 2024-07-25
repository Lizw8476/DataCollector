package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AerospikeExpirationModeChooserValue extends BaseEnumChooserValues {
   public AerospikeExpirationModeChooserValue() {
      super(AerospikeExpirationMode.values());
   }
}
