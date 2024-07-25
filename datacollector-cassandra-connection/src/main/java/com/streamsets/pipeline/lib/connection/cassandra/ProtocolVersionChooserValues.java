package com.streamsets.pipeline.lib.connection.cassandra;

import com.datastax.driver.core.ProtocolVersion;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ProtocolVersionChooserValues extends BaseEnumChooserValues {
   public ProtocolVersionChooserValues() {
      super(ProtocolVersion.class);
   }
}
