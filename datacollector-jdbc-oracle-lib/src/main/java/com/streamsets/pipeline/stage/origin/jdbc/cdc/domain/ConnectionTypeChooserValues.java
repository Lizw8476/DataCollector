package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ConnectionTypeChooserValues extends BaseEnumChooserValues {
   public ConnectionTypeChooserValues() {
      super(ConnectionTypeValues.class);
   }
}
