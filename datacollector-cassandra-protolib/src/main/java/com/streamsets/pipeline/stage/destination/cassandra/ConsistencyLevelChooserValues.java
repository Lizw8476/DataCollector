package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.ConsistencyLevel;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ConsistencyLevelChooserValues extends BaseEnumChooserValues {
   public ConsistencyLevelChooserValues() {
      super(ConsistencyLevel.values());
   }
}
