package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AerospikeGenerationPolicyChooserValue extends BaseEnumChooserValues {
   public AerospikeGenerationPolicyChooserValue() {
      super(AerospikeGenerationPolicy.values());
   }
}
