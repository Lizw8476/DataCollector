package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DeliveryGuaranteeChooserValues extends BaseEnumChooserValues {
   public DeliveryGuaranteeChooserValues() {
      super(DeliveryGuarantee.class);
   }
}
