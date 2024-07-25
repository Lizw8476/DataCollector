package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SaslMechanismsChooserValues extends BaseEnumChooserValues {
   public SaslMechanismsChooserValues() {
      super(SaslMechanisms.class);
   }
}
