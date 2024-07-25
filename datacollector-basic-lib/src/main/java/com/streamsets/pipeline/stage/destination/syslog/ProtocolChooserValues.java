package com.streamsets.pipeline.stage.destination.syslog;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ProtocolChooserValues extends BaseEnumChooserValues {
   public ProtocolChooserValues() {
      super(ProtocolType.class);
   }
}
