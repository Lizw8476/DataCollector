package com.streamsets.pipeline.stage.connection.elasticsearch;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SecurityModeChooserValues extends BaseEnumChooserValues {
   public SecurityModeChooserValues() {
      super(SecurityMode.class);
   }
}
