package com.streamsets.pipeline.stage.processor.kv;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class EvictionPolicyTypeChooserValues extends BaseEnumChooserValues {
   public EvictionPolicyTypeChooserValues() {
      super(EvictionPolicyType.class);
   }
}
