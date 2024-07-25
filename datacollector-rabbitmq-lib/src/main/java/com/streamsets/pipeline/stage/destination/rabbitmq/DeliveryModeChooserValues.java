package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DeliveryModeChooserValues extends BaseEnumChooserValues {
   public DeliveryModeChooserValues() {
      super(DeliveryMode.values());
   }
}
