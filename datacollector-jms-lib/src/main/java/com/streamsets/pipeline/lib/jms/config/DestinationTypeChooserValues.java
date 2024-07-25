package com.streamsets.pipeline.lib.jms.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DestinationTypeChooserValues extends BaseEnumChooserValues {
   public DestinationTypeChooserValues() {
      super(DestinationType.values());
   }
}
