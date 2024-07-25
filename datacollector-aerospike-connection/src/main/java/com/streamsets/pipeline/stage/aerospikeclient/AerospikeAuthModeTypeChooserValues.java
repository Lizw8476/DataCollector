package com.streamsets.pipeline.stage.aerospikeclient;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AerospikeAuthModeTypeChooserValues extends BaseEnumChooserValues {
   public AerospikeAuthModeTypeChooserValues() {
      super(AerospikeAuthMode.values());
   }
}
