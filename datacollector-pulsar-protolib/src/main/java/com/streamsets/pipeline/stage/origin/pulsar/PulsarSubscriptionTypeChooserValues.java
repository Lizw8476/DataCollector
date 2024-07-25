package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PulsarSubscriptionTypeChooserValues extends BaseEnumChooserValues {
   public PulsarSubscriptionTypeChooserValues() {
      super(PulsarSubscriptionType.values());
   }
}
