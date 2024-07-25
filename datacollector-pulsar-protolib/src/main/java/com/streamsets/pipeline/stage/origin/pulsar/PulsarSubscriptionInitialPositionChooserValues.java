package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PulsarSubscriptionInitialPositionChooserValues extends BaseEnumChooserValues {
   public PulsarSubscriptionInitialPositionChooserValues() {
      super(PulsarSubscriptionInitialPosition.values());
   }
}
